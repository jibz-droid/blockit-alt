"""UI checks for a fresh, disposable Android emulator created by the CI workflow."""
import pathlib, re, subprocess, time, xml.etree.ElementTree as ET
def adb(*args):
    return subprocess.check_output(["adb"] + list(map(str, args)), timeout=30)
def shell(*args): return adb("shell", *args).decode().strip()
def wait_for(fn, seconds=15):
    end = time.monotonic() + seconds
    while True:
        result = fn()
        if result: return result
        if time.monotonic() > end: raise AssertionError("Timed out waiting for " + str(fn))
        time.sleep(.35)
def current():
    return next((s for s in shell("dumpsys", "window").splitlines() if 'mCurrentFocus=' in s), '')
def ui():
    shell("rm","-f","/data/local/tmp/pea-ui.xml")
    for i in range(3):
        result=shell("uiautomator","dump","/data/local/tmp/pea-ui.xml")
        if "dumped" in result:break
        time.sleep(.25)
    return ET.fromstring(adb("exec-out","cat","/data/local/tmp/pea-ui.xml"))
def bounds(name):
    nodes=ui().iter("node")
    for node in nodes:
        if name=="Type END" and node.get("class")!="android.widget.EditText":continue
        if name.casefold() in (node.get("content-desc","").casefold(),node.get("text","").casefold(),node.get("hint","").casefold()):
            return list(map(int,re.findall(r'\d+',node.get('bounds'))))
    raise AssertionError("Missing control " + name + " on " + current() + " " + str([(node.get("text"),node.get("content-desc")) for node in ui().iter("node")]))
def click(name):
    l,t,r,b=bounds(name)
    shell("input","tap",(l+r)//2,(t+b)//2)
    time.sleep(.45)
def capture(title):
    dest=pathlib.Path("screens");dest.mkdir(exist_ok=True)
    raw=adb("exec-out","screencap","-p")
    assert raw.startswith(b"\x89PNG") and len(raw)>2000
    (dest/(title+".png")).write_bytes(raw)
def require_focus(activity):
    def check():
        window=current()
        if "Application Not Responding" in window and ("nexuslauncher" in window or "Pixel Launcher" in window):
            click("Wait")
            return False
        return activity in window
    wait_for(check,30)
    print("Foreground", activity, flush=True)
assert shell("getprop","ro.kernel.qemu")=="1", "CI emulator required"
pkg="com.mendelspea.focus"
service=pkg+"/.FocusService"
assert shell("settings","get","secure","enabled_accessibility_services") in ("null",""), "Fresh test profile required"
try:
    # Wait until Launcher has finished first boot before starting the test.
    time.sleep(12)
    if any("Pixel Launcher isn" in n.get("text","") for n in ui().iter("node")):
        click("Wait")
        time.sleep(5)
    shell("settings","put","secure","enabled_accessibility_services",service)
    shell("settings","put","secure","accessibility_enabled","1")
    time.sleep(2)
    shell("am","start","-W","-n",pkg+"/.MainActivity")
    require_focus("MainActivity")
    for title,control in [("Timer","SLIDE TO START"),("Bag","Pack your bag"),("Routines","Start time"),("Statistics","Drag to inspect focus history")]:
        click(title)
        bounds(control)
        capture(title)
        print("Rendered", title, flush=True)
    click("Timer")
    # Exercise the same sequence with normal Android animations enabled.
    def positions(*names):
        nodes=list(ui().iter("node"))
        result={}
        for label in names:
            match=next((n for n in nodes if label in [n.get("text"),n.get("content-desc")]),None)
            if match is None:raise AssertionError("Missing " + label)
            l,t,r,b=map(int,re.findall(r'\d+',match.get("bounds")))
            result[label]=((l+r)//2,(t+b)//2)
        return result
    points=positions("Timer","Statistics","Routines","Bag","Settings","15","45","Custom Pomodoro","Set duration in minutes")
    click("Settings")
    points.update(positions("Focus","Display","Access","Close"))
    origin=points["Close"]
    capture("Settings")
    click("Display")
    points.update(positions("Dark","Light"))
    capture("Display")
    click("Dark")
    assert positions("Close")["Close"]==origin,"Dark theme moved the menu"
    capture("Dark")
    click("Light")
    assert positions("Close")["Close"]==origin,"Light theme moved the menu"
    click("Reduce motion")
    click("Reduce motion")
    click("Access")
    assert positions("Close")["Close"]==origin,"Close target moved"
    capture("Access")
    click("Close")
    click("Custom Pomodoro")
    capture("Pomodoro")
    click("Close")
    click("Set duration in minutes")
    capture("Duration")
    click("Close")
    click("Bag")
    click("Pack your bag")
    bounds("Search apps")
    capture("Picker")
    click("Close")
    click("Routines")
    click("Start time")
    capture("Clock")
    click("Close")
    click("Timer")
    print("PASS - settings sections, theme switch, motion toggle, Pomodoro, duration, bag picker, routine time",flush=True)
    def tap_at(label,pause=.72):
        shell("input","tap",*points[label])
        time.sleep(pause)
    # Record in a separate pass so encoding overhead is excluded from frame stats.
    shell("dumpsys","gfxinfo",pkg,"reset")
    for label in ("45","15","Bag","Routines","Statistics","Timer","Settings","Display","Access","Close"):
        tap_at(label,.52)
    stats=shell("dumpsys","gfxinfo",pkg,"framestats")
    print("Animated flow",stats[:630],flush=True)
    pathlib.Path("screens/frames.txt").write_text(stats)
    require_focus("MainActivity")
    bounds("SLIDE TO START")
    movie=subprocess.Popen(["adb","shell","screenrecord","--size","540x960","--bit-rate","3200000","--time-limit","16","/sdcard/motion.mp4"])
    time.sleep(1)
    for label in ("45","15","Bag","Routines","Statistics","Timer","Settings","Display","Dark","Light","Access","Close","Custom Pomodoro"):
        tap_at(label,.84)
    if movie.wait(timeout=28)==0:
        adb("pull","/sdcard/motion.mp4","screens/motion.mp4")
    # Settle the recording without depending on coordinates from another sheet.
    if any(n.get("content-desc")=="Close" for n in ui().iter("node")):
        click("Close")
    click("Timer")
    bounds("SLIDE TO START")
    l,t,r,b=bounds("Duration ruler")
    shell("input","tap",(l+r)//2,t+2)
    time.sleep(.4)
    l,t,r,b=bounds("SLIDE TO START")
    shell("input","swipe",(l+r)//2,(t+b)//2,r-6,(t+b)//2,350)
    time.sleep(.5)
    assert "MainActivity" in current(), "A swipe outside the handle started focus"
    shell("input","swipe",l+(r-l)//14,(t+b)//2,r-9,(t+b)//2,480)
    require_focus("LockActivity")
    time.sleep(.65)
    capture("Block")
    shell("input","keyevent","KEYCODE_BACK")
    time.sleep(.6)
    require_focus("LockActivity")
    shell("input","keyevent","KEYCODE_HOME")
    time.sleep(.9)
    require_focus("LockActivity")
    time.sleep(5)
    capture("Dim")
    shell("input","keyevent","KEYCODE_BACK")
    time.sleep(.4)
    click("Add fifteen minutes")
    if "LockActivity" in current():
        shell("input","keyevent","KEYCODE_BACK")
    click("Emergency exit")
    capture("Exit")
    click("Type END")
    time.sleep(.5)
    shell("input","text","END")
    time.sleep(.5)
    assert any(n.get("class")=="android.widget.EditText" and n.get("text")=="END" for n in ui().iter("node")), "Confirmation field did not receive END"
    click("END SESSION")
    require_focus("MainActivity")
    print("PASS - Dashboard, slide, block, Back, Home, dim, extend and exit", flush=True)
except Exception:
    print("Window on failure",current())
    print(shell("logcat","-b","crash","-d")[:5500])
    capture("Failure")
    raise
finally:
    shell("settings","delete","secure","enabled_accessibility_services")
    shell("settings","put","secure","accessibility_enabled","0")
    print(shell("logcat","-b","crash","-d")[:6200])
