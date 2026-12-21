"""UI checks for a fresh, disposable Android emulator created by the CI workflow."""
import os, pathlib, re, subprocess, time, xml.etree.ElementTree as ET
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
    if "dumped" not in result: raise AssertionError("Could not read UI tree "+result)
    return ET.fromstring(adb("exec-out","cat","/data/local/tmp/pea-ui.xml"))
def bounds(name):
    nodes=ui().iter("node")
    for node in nodes:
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
pkg=os.environ.get("PEA_PACKAGE","com.mendelspea.focus")
service=pkg+"/com.mendelspea.focus.FocusService"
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
    shell("am","start","-W","-n",pkg+"/com.mendelspea.focus.MainActivity")
    require_focus("MainActivity")
    if os.environ.get("GITHUB_EVENT_NAME")=="workflow_dispatch":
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
    else:
        bounds("SLIDE TO START")
        capture("Timer")
        click("Settings")
        click("Display")
        click("Dark")
        time.sleep(.5)
        click("Close")
        time.sleep(.6)
        capture("Dark")
        click("Custom Pomodoro")
        bounds("Single round")
        click("Close")
        click("Routines")
        capture("Routines")
    for i in (2,3,1):
        click("Routine "+str(i))
        assert any(n.get("content-desc")=="Routine "+str(i) and n.get("selected")=="true" for n in ui().iter("node"))
    click("Routine Pomodoro")
    capture("Intervals")
    click("Save intervals")
    click("Start time")
    capture("Clock")
    click("Close")
    click("Timer")
    # Inspect only the app under test, on the freshly created CI emulator.
    def prefs():
        raw=adb("exec-out","run-as",pkg,"cat","shared_prefs/pea_state.xml")
        return {n.get("name"):n.get("value",n.text) for n in ET.fromstring(raw)}
    def press(x,y,duration):
        shell("input","swipe",x,y,x,y,duration)
        time.sleep(.45)
    l,t,r,b=bounds("Duration ruler")
    press((l+r)//2,b-3,1450)
    assert 60<int(prefs()["pref_work"])<180,"Ruler did not advance beyond first range"
    capture("AutoScroll")
    print("PASS - routine tabs, intervals and auto-scroll",flush=True)
    l,t,r,b=bounds("Duration ruler")
    shell("input","tap",(l+r)//2,t+2)
    time.sleep(.4)
    l,t,r,b=bounds("SLIDE TO START")
    shell("input","swipe",(l+r)//2,(t+b)//2,r-6,(t+b)//2,350)
    time.sleep(.5)
    assert "MainActivity" in current(), "A swipe outside the handle started focus"
    shell("input","swipe",l+(r-l)//14,(t+b)//2,r-9,(t+b)//2,480)
    require_focus("LockActivity")
    time.sleep(1.35)
    capture("Block")
    shell("input","keyevent","KEYCODE_BACK")
    time.sleep(.6)
    require_focus("LockActivity")
    shell("input","keyevent","KEYCODE_HOME")
    time.sleep(.6)
    require_focus("LockActivity")
    time.sleep(5)
    capture("Dim")
    shell("input","keyevent","KEYCODE_BACK")
    time.sleep(.45)
    nodes=ui()
    assert not any(v in ET.tostring(nodes,encoding="unicode") for v in ("SLIDE TO EXIT","Emergency exit","End session","Free exits"))
    shell("am","start","-W","-a","android.settings.SETTINGS")
    time.sleep(1)
    require_focus("com.android.settings")
    shell("input","keyevent","KEYCODE_HOME")
    time.sleep(.8)
    require_focus("LockActivity")
    wait_for(lambda:"MainActivity" in current(),75)
    assert prefs().get("active")=="false","Block did not end naturally"
    print("PASS - start, Back, Home, dim, system settings and natural end",flush=True)
    click("Settings")
    click("Display")
    click("Dim when idle")
    click("Close")
    click("Routines")
    click("Routine 2")
    def set_time(which,minute):
        click(which+" time")
        for field,value in [("Hour",minute//60),("Minute",minute%60)]:
            click(field)
            shell("input","keyevent","KEYCODE_MOVE_END","KEYCODE_DEL","KEYCODE_DEL")
            shell("input","text",str(value).zfill(2))
        click("Set time")
    hr,mn=map(int,shell("date","+%H:%M").split(":"))
    start=(hr*60+mn-1)%1440
    set_time("Start",start)
    set_time("End",(start+60)%1440)
    assert int(prefs()["routine1_duration"])==60
    click("Enable routine")
    click("Enable")
    require_focus("LockActivity")
    time.sleep(1.35)
    capture("RoutineBlock")
    before=int(prefs()["end"])
    def wake():
        shell("input","keyevent","KEYCODE_BACK")
        time.sleep(.4)
    # Two asynchronous clocks may keep uiautomator dump waiting forever for
    # a one-second idle interval. Read the live Activity's View tree instead.
    def live_controls():
        hierarchy=shell("dumpsys","activity","top")
        stack=[]; result={}
        for line in hierarchy.splitlines():
            match=re.match(r'^( +)[^ ]+?\{.*? (-?\d+),(-?\d+)-(-?\d+),(-?\d+)(?: |\})',line)
            if not match:continue
            depth=len(match[1]);l,t,r,b=map(int,match.groups()[1:])
            while stack and stack[-1][0]>=depth:stack.pop()
            _,px,py=stack[-1] if stack else (0,0,0)
            stack.append((depth,px+l,py+t))
            for ident in ("pomo_toggle","pomo_next","extend_block"):
                if "id/"+ident in line:result[ident]=(px+(l+r)//2,py+(t+b)//2)
        if len(result)==3:return result
        print("Looking up controls in accessibility tree",flush=True)
        nodes=list(ui().iter("node"))
        for node in nodes:
            ident=node.get("resource-id","").split("/")[-1]
            if ident in ("pomo_toggle","pomo_next","extend_block"):
                l,t,r,b=map(int,re.findall(r'\d+',node.get("bounds")))
                result[ident]=((l+r)//2,(t+b)//2)
        assert len(result)==3,result
        return result
    controls=live_controls()
    print("Live controls",controls,flush=True)
    def active_click(name):
        shell("input","tap",*controls["pomo_next" if name=="Skip" else "pomo_toggle"])
        time.sleep(.6)
    active_click("Pause")
    assert prefs()["pomo_paused"]=="true"
    active_click("Skip")
    assert int(prefs()["pomo_offset"])==25*60000
    wake()
    capture("Paused")
    active_click("Resume")
    assert prefs()["pomo_paused"]=="false" and int(prefs()["end"])==before
    wake()
    x,y=controls["extend_block"]
    wake()
    shell("input","tap",x,y)
    press(x,y,700)
    assert int(prefs()["end"])==before,"Short input extended a block"
    wake()
    press(x,y,2450)
    post=prefs()
    assert int(post["end"])==before+15*60000 and post["extensions"]=="1"
    assert int(post["pomo_offset"])==25*60000
    capture("Extended")
    print("PASS - independent routine clock, pause, skip, resume, tap, short hold and full hold",flush=True)
    adb("reboot")
    time.sleep(5)
    def restarted():
        try:return shell("getprop","sys.boot_completed")=="1"
        except subprocess.SubprocessError:return False
    wait_for(restarted,155)
    shell("input","keyevent","82")
    time.sleep(10)
    shell("input","keyevent","KEYCODE_HOME")
    time.sleep(1)
    require_focus("LockActivity")
    wake()
    capture("Restart")
    restored=prefs()
    assert restored["end"]==post["end"] and restored["pomo_anchor"]==post["pomo_anchor"]
    assert restored["active"]=="true"
    print("PASS - reboot with live block and independent clock",flush=True)
except Exception:
    print("Window on failure",current())
    print(shell("logcat","-b","crash","-d")[:5500])
    capture("Failure")
    raise
finally:
    shell("settings","delete","secure","enabled_accessibility_services")
    shell("settings","put","secure","accessibility_enabled","0")
    print(shell("logcat","-b","crash","-d")[:6200])
