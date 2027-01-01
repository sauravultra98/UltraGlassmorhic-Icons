P=com.sauravultra.ultraglassmorphic; R=_review; D=_review; mkdir -p $R
if ls art/wallpapers/*.svg >/dev/null 2>&1; then     # wallpaper drawings -> 1440x3120 webp wallpapers
  sudo apt-get install -qy librsvg2-bin >/dev/null 2>&1; mkdir -p /tmp/wall
  ls art/wallpapers/*.svg | xargs -P4 -I{} sh -c 'rsvg-convert -w 1440 -h 3120 {} -o /tmp/wall/$(basename {} .svg).png'
  python3 -c "
import glob,os
from PIL import Image
ps=glob.glob('/tmp/wall/*.png')
for p in ps: Image.open(p).convert('RGB').save('app/src/main/res/drawable-nodpi/'+os.path.basename(p)[:-4]+'.webp', quality=90, method=4)
print('--- wallpapers', len(ps))
"
fi
if ls art/icons/*.svg >/dev/null 2>&1; then          # icon drawings -> webp icons, committed with the screenshots
  sudo apt-get install -qy librsvg2-bin >/dev/null 2>&1; mkdir -p /tmp/art
  ls art/icons/*.svg | xargs -P4 -I{} sh -c 'rsvg-convert -w 384 -h 384 {} -o /tmp/art/$(basename {} .svg).png'
  python3 -c "
import glob,os
import multiprocessing as mp
from PIL import Image
def cv(p): Image.open(p).save('app/src/main/res/drawable-nodpi/'+os.path.basename(p)[:-4]+'.webp', quality=88, method=4)
ps=glob.glob('/tmp/art/*.png')
with mp.get_context('fork').Pool(8) as pool: pool.map(cv, ps, 16)
print('--- art', len(ps))
"
fi
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb logcat -c
shot(){ adb exec-out screencap -p > $R/raw.png; python3 -c "from PIL import Image; i=Image.open('$R/raw.png').convert('RGB'); i.thumbnail((540,1200)); i.save('$R/$1.jpg',quality=88)"; rm $R/raw.png; }
tap(){ adb shell uiautomator dump /sdcard/u.xml >/dev/null; adb shell cat /sdcard/u.xml > /tmp/u.xml; c=$(python3 - "$1" "$2" <<'Y'
import re,sys
for n in re.findall(r'<node[^>]*>',open('/tmp/u.xml').read()):
    m=re.search(sys.argv[1]+r'="([^"]*)"',n)
    if m and re.fullmatch(sys.argv[2],m.group(1),re.I):
        b=list(map(int,re.findall(r'\d+',re.search(r'bounds="([^"]*)"',n).group(1)))); print((b[0]+b[2])//2,(b[1]+b[3])//2); break
Y
); echo "tap $2 at $c"; [ -n "$c" ] && adb shell input tap $c; }
shade(){ adb shell cmd statusbar collapse; tap text "Close app" >/dev/null 2>&1; sleep 1; }   # also dismisses "isn't responding"
prefs(){ printf '%s\n' "<?xml version='1.0' encoding='utf-8' standalone='yes' ?>" '<map>' '<string name="city">Mumbai</string>' '<string name="lat">19.07283</string>' '<string name="lon">72.88261</string>' '<int name="glass" value="0" />' '</map>' > /tmp/widgets.xml
  adb push /tmp/widgets.xml /data/local/tmp/widgets.xml >/dev/null; adb shell chmod 644 /data/local/tmp/widgets.xml
  adb shell run-as $P sh -c "'mkdir -p shared_prefs && cp /data/local/tmp/widgets.xml shared_prefs/widgets.xml'"; }
add(){ for i in 1 2 3 4 5 6; do tap content-desc "Add $1 to the home screen" | grep -q ' at [0-9]' && break; adb shell input swipe 540 1700 540 1100 400; sleep 1; done; sleep 3
  tap text "add to home screen" || true; sleep 3; }
top(){ for i in 1 2 3 4 5; do adb shell input swipe 540 900 540 1900 200; done; sleep 1; }
pages(){ for p in 1 2 3; do shot "$1_page$p"; adb shell input swipe 1000 650 80 650 250; sleep 3; done; adb shell input keyevent 3; sleep 2; adb shell input keyevent 3; sleep 2; }
{
sleep 45; shade; shade
adb shell am force-stop $P; prefs
adb shell am start -W -n $P/.MainActivity; sleep 10
tap text Icons; sleep 4; shot 0_icons; adb shell input swipe 540 1700 540 900 300; sleep 3; shot 0_icons2; tap text "Glass Shapes"; sleep 4; shot 0_duo; adb shell input keyevent 4; sleep 2
echo "--- previews"; adb shell am start -W -n $P/.PreviewDump; sleep 3
for k in glass_clock frost_card search_prism shape_clock shape_digital shape_weather shape_calendar shape_search shape_battery shape_clock_duo shape_digital_duo shape_weather_duo shape_calendar_duo shape_search_duo shape_battery_duo shape_clock_milk shape_digital_milk shape_weather_milk shape_calendar_milk shape_search_milk shape_battery_milk shape_clock_blur shape_digital_blur shape_weather_blur shape_calendar_blur shape_search_blur shape_battery_blur redglass_clock redglass_dial redglass_clock_duo redglass_dial_duo redglass_clock_milk redglass_dial_milk redglass_clock_blur redglass_dial_blur; do adb exec-out run-as $P cat files/widget_preview_$k.png > $R/preview_$k.png
  python3 -c "from PIL import Image; i=Image.open('$R/preview_$k.png'); print(i.size); i.save('$D/widget_preview_$k.webp', quality=88, method=6)"; done
shade; adb shell am start -W -n $P/.MainActivity >/dev/null; sleep 2
tap text Walls; sleep 3; adb shell input tap 300 800; sleep 3; tap text Both; sleep 10; shade; sleep 5; shade
adb shell am start -W -n $P/.MainActivity >/dev/null; sleep 3; tap text Widgets; sleep 3; top; shot 1_widgets_page
for w in "Frosted clock card" "Shape clock" "Shape weather"; do
  shade; adb shell am start -W -n $P/.MainActivity >/dev/null; sleep 3; tap text Widgets; sleep 2; top
  add "$w"
done
shade; adb shell input keyevent 3; sleep 2; adb shell input keyevent 3; sleep 6; pages 2_home
adb shell input swipe 1000 650 80 650 250; sleep 3; shot 3_before; sleep 65; shot 3_after
echo "--- clock alarm"; adb shell dumpsys alarm | grep -B1 -A3 CLOCK_TICK | head -12
echo "--- widgets placed"; adb shell dumpsys appwidget | grep -E "provider=" | grep -i ultra | sort | uniq -c
echo "--- crashes"; adb logcat -d | grep -E "FATAL EXCEPTION|E AndroidRuntime|ANR in $P|Error inflating|Failed to inflate|can't load widget|Problem loading widget" | head -40
} 2>&1 | tee $R/run.txt
