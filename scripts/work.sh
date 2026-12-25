P=com.sauravultra.ultraglassmorphic; R=_review
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb logcat -c
shot(){ adb exec-out screencap -p > $R/raw.png; python3 -c "from PIL import Image; i=Image.open('$R/raw.png').convert('RGB'); i.thumbnail((540,1200)); i.save('$R/$1.jpg',quality=85)"; rm $R/raw.png; }
tap(){ adb shell uiautomator dump /sdcard/u.xml >/dev/null; adb shell cat /sdcard/u.xml > /tmp/u.xml; c=$(python3 - "$1" <<'Y'
import re,sys
for n in re.findall(r'<node[^>]*>',open('/tmp/u.xml').read()):
    if f'text="{sys.argv[1]}"' in n:
        b=list(map(int,re.findall(r'\d+',re.search(r'bounds="([^"]*)"',n).group(1)))); print((b[0]+b[2])//2,(b[1]+b[3])//2); break
Y
); echo "tap $1 at $c"; [ -n "$c" ] && adb shell input tap $c; }
{
adb shell am start -W -n $P/.MainActivity; sleep 5; shot 1_icons
for c in c a m e r a; do adb shell input text $c; sleep 1; done; sleep 2; shot 2_camera; for i in 1 2 3 4 5 6; do adb shell input keyevent 67; done; sleep 2
tap Widgets; sleep 3; shot 3_widgets; adb shell input swipe 540 1700 540 700 600; sleep 2; shot 4_widgets
tap Walls; sleep 3; shot 5_walls
adb shell input tap 300 800; sleep 3; shot 6_view
adb shell input swipe 900 1000 200 1000 150; sleep 2; shot 7_swiped
adb shell input swipe 900 1000 200 1000 700; sleep 2; shot 8_swiped
tap Download; sleep 4; shot 9_download; adb shell dumpsys package $P | grep -E "versionName|versionCode"
adb shell find /sdcard/Pictures -type f -exec ls -l {} +
tap "Scrolling: off"; sleep 1; tap Both; sleep 6; shot 10_set
adb shell dumpsys wallpaper | grep -E "mWidth|mHeight|Desired|mCropHint|name=" | head -20
adb shell input keyevent 4; sleep 2; shot 11_back; echo "--- crashes"; adb logcat -d | grep -E "FATAL EXCEPTION|E AndroidRuntime|ANR in $P" | head -40
} 2>&1 | tee $R/run.txt
