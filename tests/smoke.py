"""Cold launch and real UI checks against the minified release on Android."""
import re
import subprocess
import time
import xml.etree.ElementTree as ET

PKG = "it.mdovideo.accantona"
COMPONENT = PKG + "/.MainActivity"

def adb(*args, check=True):
    p = subprocess.run(["adb", *args], stdout=subprocess.PIPE, stderr=subprocess.STDOUT,
                       text=True, timeout=40, check=check)
    return p.stdout

def snapshot():
    last = ""
    for _ in range(5):
        try:
            adb("shell", "uiautomator", "dump", "/sdcard/accantona-smoke.xml")
            last = adb("shell", "cat", "/sdcard/accantona-smoke.xml")
            return ET.fromstring(last[last.index("<?xml"):])
        except (ValueError, ET.ParseError, subprocess.SubprocessError):
            time.sleep(2)
    raise AssertionError("Could not read UI hierarchy: " + last[:400])

def nodes():
    return list(snapshot().iter("node"))

def wait_text(*texts):
    for _ in range(5):
        doc = nodes()
        content = " ".join(n.attrib.get("text", "") for n in doc)
        if all(t in content for t in texts):
            return
        time.sleep(1)
    raise AssertionError("Expected text " + repr(texts) + "; found " + content[:1200])

def tap(name):
    for el in nodes():
        if name in (el.attrib.get("text"), el.attrib.get("content-desc")):
            x1,y1,x2,y2 = map(int,re.findall(r"\d+", el.attrib["bounds"]))
            adb("shell", "input", "tap", str((x1+x2)//2), str((y1+y2)//2))
            time.sleep(1)
            return
    raise AssertionError("No visible control: " + name)

def launch(night):
    adb("shell", "am", "force-stop", PKG)
    adb("shell", "cmd", "uimode", "night", night)
    time.sleep(1)
    print(adb("shell", "am", "start", "-W", "-n", COMPONENT))
    wait_text("Accantona", "Da accantonare")
    assert adb("shell", "pidof", PKG, check=False).strip(), "App did not stay alive"

try:
    adb("shell", "settings", "put", "secure", "show_ime_with_hard_keyboard", "0")
    for mode in ("yes", "no"):
        launch(mode)
        tap("Importo in euro")
        adb("shell", "input", "text", "300")
        # Hide IME only when it is actually showing.
        if re.search(r"mInputShown=true|mIsInputViewShown=true", adb("shell", "dumpsys", "input_method")):
            adb("shell", "input", "keyevent", "4")
        wait_text("90,00", "210,00")
        tap("Storico")
        wait_text("Riepilogo annuale", "Incassi registrati")
        tap("Calcola")
        wait_text("Importo incassato")
        print("PASS: cold launch, exact 30/70, history navigation, night=" + mode)
    print("Accantona release smoke tests passed")
except Exception:
    print(adb("logcat", "-d", "-s", "AndroidRuntime:E", check=False))
    raise
