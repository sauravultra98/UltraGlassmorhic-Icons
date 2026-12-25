P=com.sauravultra.ultraglassmorphic; R=_review; mkdir -p $R
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb logcat -c
shot(){ adb exec-out screencap -p > $R/raw.png; python3 -c "from PIL import Image; i=Image.open('$R/raw.png').convert('RGB'); i.thumbnail((540,1200)); i.save('$R/$1.jpg',quality=88)"; rm $R/raw.png; }
# tap ATTR REGEX: taps the first node whose attribute matches
tap(){ adb shell uiautomator dump /sdcard/u.xml >/dev/null; adb shell cat /sdcard/u.xml > /tmp/u.xml; c=$(python3 - "$1" "$2" <<'Y'
import re,sys
for n in re.findall(r'<node[^>]*>',open('/tmp/u.xml').read()):
    m=re.search(sys.argv[1]+r'="([^"]*)"',n)
    if m and re.fullmatch(sys.argv[2],m.group(1),re.I):
        b=list(map(int,re.findall(r'\d+',re.search(r'bounds="([^"]*)"',n).group(1)))); print((b[0]+b[2])//2,(b[1]+b[3])//2); break
Y
); echo "tap $2 at $c"; [ -n "$c" ] && adb shell input tap $c; }
prefs(){ printf '%s\n' "<?xml version='1.0' encoding='utf-8' standalone='yes' ?>" '<map>' '<string name="city">Mumbai</string>' '<string name="lat">19.07283</string>' '<string name="lon">72.88261</string>' "<int name=\"glass\" value=\"$1\" />" '</map>' > /tmp/widgets.xml
  adb push /tmp/widgets.xml /data/local/tmp/widgets.xml >/dev/null; adb shell chmod 644 /data/local/tmp/widgets.xml
  adb shell run-as $P sh -c "'mkdir -p shared_prefs && cp /data/local/tmp/widgets.xml shared_prefs/widgets.xml'"; }
add(){ for i in 1 2 3 4 5 6; do tap content-desc "Add $1 to the home screen" | grep -q ' at [0-9]' && break; adb shell input swipe 540 1700 540 1100 400; sleep 1; done; sleep 3
  adb shell uiautomator dump /sdcard/u.xml >/dev/null; adb shell cat /sdcard/u.xml > $R/pin-dialog.xml
  tap text "add to home screen|add|add automatically" || true; sleep 3; }
{
adb shell am force-stop $P; prefs 0
adb shell am start -W -n $P/.MainActivity; sleep 6
tap text Walls; sleep 3; adb shell input tap 300 800; sleep 3; tap text Both; sleep 6; adb shell input keyevent 4; sleep 2
tap text Widgets; sleep 4; shot 1_widgets_page
adb shell input swipe 540 1600 540 900 500; sleep 2; shot 2_widgets_page
for w in "Frosted search and weather" "Frosted weather pill" "Frosted clock and weather" "Frosted weather" "Frosted dial"; do
  adb shell am start -W -n $P/.MainActivity >/dev/null; sleep 2; tap text Widgets; sleep 2; adb shell input swipe 540 900 540 1700 300; sleep 1
  add "$w"
done
adb shell input keyevent 3; sleep 6; shot 3_home_clear
adb shell input swipe 900 1300 150 1300 400; sleep 3; shot 4_home_clear_page2
adb shell input swipe 150 1300 900 1300 400; sleep 2
for g in Milky Dark; do
  adb shell am start -W -n $P/.MainActivity >/dev/null; sleep 2; tap text Widgets; sleep 2; adb shell input swipe 540 900 540 1700 300; sleep 1
  tap text $g; sleep 3; [ $g = Milky ] && shot 5_widgets_milky
  adb shell input keyevent 3; sleep 5; shot "6_home_$g"; adb shell input swipe 900 1300 150 1300 400; sleep 3; shot "7_home_${g}_page2"; adb shell input swipe 150 1300 900 1300 400; sleep 2
done
echo "--- widgets placed"; adb shell dumpsys appwidget | grep -E "provider=|ComponentInfo" | grep -i ultra | sort | uniq -c
echo "--- prefs"; adb shell run-as $P cat shared_prefs/widgets.xml | cut -c1-200
echo "--- crashes"; adb logcat -d | grep -E "FATAL EXCEPTION|E AndroidRuntime|ANR in $P|Couldn't|Error inflating|Failed to inflate|can't load widget" | head -40
} 2>&1 | tee $R/run.txt
