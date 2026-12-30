import json, os, shutil, sys, threading, urllib.parse, urllib.request
import tkinter as tk
from tkinter import filedialog, messagebox
import minecraft_launcher_lib as mll

MC = "1.21.11"

def install(jar):
    root_dir = mll.utils.get_minecraft_directory()
    mods = os.path.join(root_dir, "mods")
    os.makedirs(mods, exist_ok=True)
    mll.fabric.install_fabric(MC, root_dir)
    q = urllib.parse.urlencode({"game_versions": json.dumps([MC]), "loaders": '["fabric"]'})
    req = urllib.request.Request("https://api.modrinth.com/v2/project/fabric-api/version?" + q,
                                 headers={"User-Agent": "EmberFX-installer"})
    with urllib.request.urlopen(req) as resp:
        f = json.load(resp)[0]["files"][0]
    urllib.request.urlretrieve(f["url"], os.path.join(mods, f["filename"]))
    shutil.copy(jar, os.path.join(mods, "emberfx.jar"))

def run():
    jar = filedialog.askopenfilename(title="Выбери emberfx-1.0.0.jar", filetypes=[("Мод", "*.jar")])
    if not jar:
        return
    btn.config(state="disabled", text="Устанавливаю...")
    def work():
        try:
            install(jar)
            msg = "Готово! В лаунчере Minecraft выбери версию fabric-loader для " + MC
        except Exception as e:
            msg = "Ошибка: " + str(e)
        app.after(0, lambda: (messagebox.showinfo("EmberFX", msg),
                              btn.config(state="normal", text="Установить")))
    threading.Thread(target=work, daemon=True).start()

app = tk.Tk()
app.title("EmberFX"); app.geometry("360x200"); app.configure(bg="#140a08")
tk.Label(app, text="EmberFX", font=("Segoe UI", 26, "bold"), fg="#ff6a1a", bg="#140a08").pack(pady=30)
btn = tk.Button(app, text="Установить", command=run, font=("Segoe UI", 12),
                bg="#ff6a1a", fg="white", relief="flat", padx=24, pady=6)
btn.pack()
app.mainloop()
