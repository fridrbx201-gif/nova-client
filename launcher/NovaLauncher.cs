using System;
using System.Collections;
using System.Collections.Generic;
using System.Diagnostics;
using System.Drawing;
using System.IO;
using System.Net;
using System.Text;
using System.Threading;
using System.Web.Script.Serialization;
using System.Windows.Forms;

// Installs Fabric and NOVA Client as a profile of the official Minecraft Launcher.
// Sign-in and game start stay in the official launcher.
class NovaLauncher : Form
{
    const string Game = "1.21.11";
    const string Repo = "fridrbx201-gif/nova-client";
    static readonly string Mc = Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.ApplicationData), ".minecraft");

    readonly Label status = new Label();
    readonly ComboBox memory = new ComboBox();
    readonly Button install = new Button();
    readonly Button play = new Button();

    [STAThread]
    static void Main()
    {
        ServicePointManager.SecurityProtocol = (SecurityProtocolType)3072; // TLS 1.2
        Application.EnableVisualStyles();
        Application.Run(new NovaLauncher());
    }

    NovaLauncher()
    {
        Text = "NOVA Launcher";
        ClientSize = new Size(420, 280);
        FormBorderStyle = FormBorderStyle.FixedSingle;
        MaximizeBox = false;
        StartPosition = FormStartPosition.CenterScreen;
        BackColor = Color.FromArgb(18, 16, 26);
        ForeColor = Color.White;
        Font = new Font("Segoe UI", 10);

        Label title = new Label();
        title.Text = "NOVA CLIENT";
        title.Font = new Font("Segoe UI", 24, FontStyle.Bold);
        title.ForeColor = Color.FromArgb(180, 160, 255);
        title.SetBounds(0, 15, 420, 50);
        title.TextAlign = ContentAlignment.MiddleCenter;

        Label version = new Label();
        version.Text = "Minecraft " + Game + " + Fabric.   Память:";
        version.SetBounds(30, 83, 280, 25);

        memory.DropDownStyle = ComboBoxStyle.DropDownList;
        memory.Items.AddRange(new object[] { "2 GB", "3 GB", "4 GB", "6 GB", "8 GB" });
        memory.SelectedIndex = 1;
        memory.SetBounds(310, 80, 80, 28);

        Style(install, "УСТАНОВИТЬ / ОБНОВИТЬ", 120);
        Style(play, "PLAY", 170);
        install.Click += delegate { Install(); };
        play.Click += delegate { Play(); };

        status.Text = "Закройте официальный лаунчер и нажмите «Установить».";
        status.SetBounds(30, 220, 360, 50);
        status.TextAlign = ContentAlignment.MiddleCenter;

        Controls.AddRange(new Control[] { title, version, memory, install, play, status });
    }

    void Style(Button b, string text, int top)
    {
        b.Text = text;
        b.SetBounds(30, top, 360, 40);
        b.FlatStyle = FlatStyle.Flat;
        b.FlatAppearance.BorderSize = 0;
        b.BackColor = Color.FromArgb(110, 80, 220);
    }

    void Say(string s)
    {
        BeginInvoke((Action)delegate { status.Text = s; });
    }

    void Install()
    {
        install.Enabled = false;
        int gb = int.Parse(memory.Text.Split(' ')[0]);
        Thread t = new Thread(delegate()
        {
            try { DoInstall(gb); Say("Готово. Нажмите PLAY и выберите профиль NOVA Client."); }
            catch (Exception e) { Say("Ошибка: " + e.Message); }
            finally { BeginInvoke((Action)delegate { install.Enabled = true; }); }
        });
        t.IsBackground = true;
        t.Start();
    }

    static WebClient Web()
    {
        WebClient w = new WebClient();
        w.Encoding = Encoding.UTF8;
        w.Headers.Add("User-Agent", "NovaLauncher (github.com/" + Repo + ")");
        return w;
    }

    static object Json(string text)
    {
        JavaScriptSerializer s = new JavaScriptSerializer();
        s.MaxJsonLength = int.MaxValue;
        return s.DeserializeObject(text);
    }

    static object Get(string url) { return Json(Web().DownloadString(url)); }

    static Dictionary<string, object> Map(object o) { return (Dictionary<string, object>)o; }

    static void Download(string url, string file)
    {
        string part = file + ".part";
        Web().DownloadFile(url, part);
        if (File.Exists(file)) File.Delete(file);
        File.Move(part, file);
    }

    void DoInstall(int gb)
    {
        List<string> profiles = new List<string>();
        foreach (string name in new string[] { "launcher_profiles.json", "launcher_profiles_microsoft_store.json" })
        {
            string f = Path.Combine(Mc, name);
            if (File.Exists(f)) profiles.Add(f);
        }
        if (profiles.Count == 0) throw new Exception("Сначала один раз откройте официальный лаунчер Minecraft.");

        Say("Устанавливаю Fabric...");
        object[] loaders = (object[])Get("https://meta.fabricmc.net/v2/versions/loader/" + Game);
        string loader = (string)Map(Map(loaders[0])["loader"])["version"];
        string id = "fabric-loader-" + loader + "-" + Game;
        string dir = Path.Combine(Mc, "versions", id);
        Directory.CreateDirectory(dir);
        Download("https://meta.fabricmc.net/v2/versions/loader/" + Game + "/" + loader + "/profile/json", Path.Combine(dir, id + ".json"));

        // A separate game folder, so the user's own mods are not touched.
        string gameDir = Path.Combine(Mc, "nova");
        string mods = Path.Combine(gameDir, "mods");
        Directory.CreateDirectory(mods);

        Say("Скачиваю Fabric API...");
        object[] versions = (object[])Get("https://api.modrinth.com/v2/project/fabric-api/version?game_versions=%5B%22" + Game + "%22%5D&loaders=%5B%22fabric%22%5D");
        object[] files = (object[])Map(versions[0])["files"];
        Dictionary<string, object> api = Map(files[0]);
        Replace(mods, "fabric-api-*.jar", (string)api["url"], Path.GetFileName((string)api["filename"]));

        Say("Скачиваю NOVA Client...");
        object[] assets = (object[])Map(Get("https://api.github.com/repos/" + Repo + "/releases/latest"))["assets"];
        bool found = false;
        foreach (object a in assets)
        {
            string name = (string)Map(a)["name"];
            if (!name.EndsWith(".jar")) continue;
            Replace(mods, "nova-client-*.jar", (string)Map(a)["browser_download_url"], Path.GetFileName(name));
            found = true;
        }
        if (!found) throw new Exception("В релизе нет файла мода.");

        Say("Создаю профиль...");
        foreach (string file in profiles)
        {
            Dictionary<string, object> root = Map(Json(File.ReadAllText(file)));
            if (!root.ContainsKey("profiles")) root["profiles"] = new Dictionary<string, object>();
            string now = DateTime.UtcNow.ToString("yyyy-MM-ddTHH:mm:ss.fffZ");
            Dictionary<string, object> p = new Dictionary<string, object>();
            p["name"] = "NOVA Client";
            p["type"] = "custom";
            p["lastVersionId"] = id;
            p["gameDir"] = gameDir;
            p["javaArgs"] = "-Xmx" + gb + "G";
            p["icon"] = "Furnace";
            p["created"] = now;
            p["lastUsed"] = now;
            Map(root["profiles"])["nova-client"] = p;
            File.Copy(file, file + ".nova-backup", true);
            JavaScriptSerializer s = new JavaScriptSerializer();
            s.MaxJsonLength = int.MaxValue;
            File.WriteAllText(file, s.Serialize(root), new UTF8Encoding(false));
        }
    }

    static void Replace(string folder, string oldPattern, string url, string name)
    {
        string target = Path.Combine(folder, name);
        Download(url, target);
        foreach (string old in Directory.GetFiles(folder, oldPattern))
            if (!string.Equals(old, target, StringComparison.OrdinalIgnoreCase)) File.Delete(old);
    }

    void Play()
    {
        try
        {
            string classic = Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.ProgramFilesX86), "Minecraft Launcher", "MinecraftLauncher.exe");
            if (File.Exists(classic)) Process.Start(classic);
            else Process.Start("explorer.exe", "shell:AppsFolder\\Microsoft.4297127D64EC6_8wekyb3d8bbwe!Minecraft");
            status.Text = "Выберите профиль NOVA Client и нажмите «Играть».";
        }
        catch (Exception e) { status.Text = "Откройте лаунчер Minecraft вручную. " + e.Message; }
    }
}
