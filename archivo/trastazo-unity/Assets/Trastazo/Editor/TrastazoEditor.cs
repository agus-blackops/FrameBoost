using System.IO;
using UnityEditor;
using UnityEditor.SceneManagement;
using UnityEngine;

namespace TrastazoUnityEditor
{
    /** Project setup and the Trastazo menu: create the scene, build for Android / Windows / Linux / macOS. */
    [InitializeOnLoad]
    public static class TrastazoEditor
    {
        private const string ScenePath = "Assets/Scenes/Trastazo.unity";
        private const string SetupKey = "Trastazo.ProjectSetupDone";

        static TrastazoEditor()
        {
            // once per machine: sensible player settings for this game
            if (EditorPrefs.GetBool(SetupKey + Version + Application.dataPath, false)) return;
            EditorApplication.delayCall += () =>
            {
                ConfigurePlayerSettings();
                EditorPrefs.SetBool(SetupKey + Version + Application.dataPath, true);
            };
        }

        public const string Version = "6.2";
        public const int AndroidVersionCode = 36;

        /** Unity 6 player settings: Android 13 (API 33) or newer, 64-bit ARM with IL2CPP; Windows 10/11 64-bit. */
        [MenuItem("Trastazo/Configurar proyecto")]
        public static void ConfigurePlayerSettings()
        {
            PlayerSettings.productName = "Trastazo Playground";
            PlayerSettings.companyName = "FrameBoost";
            PlayerSettings.bundleVersion = Version;
            PlayerSettings.colorSpace = ColorSpace.Gamma;          // the game's colors are plain sRGB values
            PlayerSettings.defaultInterfaceOrientation = UIOrientation.AutoRotation;
            PlayerSettings.allowedAutorotateToPortrait = false;
            PlayerSettings.allowedAutorotateToPortraitUpsideDown = false;
            PlayerSettings.allowedAutorotateToLandscapeLeft = true;
            PlayerSettings.allowedAutorotateToLandscapeRight = true;
            PlayerSettings.runInBackground = false;
            // Android: Android 13 or newer only, 64-bit ARM (every Android 13 phone), IL2CPP
            PlayerSettings.Android.bundleVersionCode = AndroidVersionCode;
            PlayerSettings.Android.minSdkVersion = (AndroidSdkVersions)33;
            PlayerSettings.Android.targetSdkVersion = (AndroidSdkVersions)34;
            PlayerSettings.Android.targetArchitectures = AndroidArchitecture.ARM64;
#if UNITY_2021_2_OR_NEWER
            PlayerSettings.SetScriptingBackend(UnityEditor.Build.NamedBuildTarget.Android, ScriptingImplementation.IL2CPP);
            PlayerSettings.SetApplicationIdentifier(UnityEditor.Build.NamedBuildTarget.Android, "com.frameboost.trastazo");
#else
            PlayerSettings.SetScriptingBackend(BuildTargetGroup.Android, ScriptingImplementation.IL2CPP);
            PlayerSettings.SetApplicationIdentifier(BuildTargetGroup.Android, "com.frameboost.trastazo");
#endif
            // Graphics: Vulkan only, no OpenGL (December update part 2)
            PlayerSettings.SetUseDefaultGraphicsAPIs(BuildTarget.Android, false);
            PlayerSettings.SetGraphicsAPIs(BuildTarget.Android, new[] { UnityEngine.Rendering.GraphicsDeviceType.Vulkan });
            PlayerSettings.SetUseDefaultGraphicsAPIs(BuildTarget.StandaloneWindows64, false);
            PlayerSettings.SetGraphicsAPIs(BuildTarget.StandaloneWindows64, new[] { UnityEngine.Rendering.GraphicsDeviceType.Vulkan });
            PlayerSettings.SetUseDefaultGraphicsAPIs(BuildTarget.StandaloneLinux64, false);
            PlayerSettings.SetGraphicsAPIs(BuildTarget.StandaloneLinux64, new[] { UnityEngine.Rendering.GraphicsDeviceType.Vulkan });
            // Windows 10 / 11: 64-bit, starts in a resizable 1280x720 window (F11 for full screen)
            PlayerSettings.fullScreenMode = FullScreenMode.Windowed;
            PlayerSettings.defaultScreenWidth = 1280;
            PlayerSettings.defaultScreenHeight = 720;
            PlayerSettings.resizableWindow = true;
            Debug.Log("Trastazo: ajustes de Unity 6 configurados (Android 13+, Windows 10/11 64 bits, solo Vulkan).");
        }

        [MenuItem("Trastazo/Crear escena")]
        public static void CreateScene()
        {
            Directory.CreateDirectory("Assets/Scenes");
            var scene = EditorSceneManager.NewScene(NewSceneSetup.EmptyScene, NewSceneMode.Single);
            var go = new GameObject("Trastazo");
            go.AddComponent<TrastazoApp>();
            EditorSceneManager.SaveScene(scene, ScenePath);
            EditorBuildSettings.scenes = new[] { new EditorBuildSettingsScene(ScenePath, true) };
            Debug.Log("Trastazo: escena creada en " + ScenePath);
        }

        private static string[] Scenes()
        {
            if (!File.Exists(ScenePath)) CreateScene();
            return new[] { ScenePath };
        }

        private static void Build(BuildTarget target, string path)
        {
            ConfigurePlayerSettings();
            Directory.CreateDirectory(Path.GetDirectoryName(path));
            var options = new BuildPlayerOptions { scenes = Scenes(), locationPathName = path, target = target, options = BuildOptions.None };
            var report = BuildPipeline.BuildPlayer(options);
            Debug.Log("Trastazo: compilación " + target + " -> " + report.summary.result + " (" + path + ")");
            if (Application.isBatchMode && report.summary.result != UnityEditor.Build.Reporting.BuildResult.Succeeded) EditorApplication.Exit(1);
        }

        [MenuItem("Trastazo/Compilar/Android (APK)")]
        public static void BuildAndroid() { EditorUserBuildSettings.buildAppBundle = false; Build(BuildTarget.Android, "Builds/Android/Trastazo-" + Version + ".apk"); }

        [MenuItem("Trastazo/Compilar/Windows 10-11 (64 bits)")]
        public static void BuildWindows() { Build(BuildTarget.StandaloneWindows64, "Builds/Windows/Trastazo.exe"); }

        /**
         * For continuous integration (GameCI unity-builder, buildMethod: TrastazoUnityEditor.TrastazoEditor.BuildCI):
         * reads -buildTarget and -customBuildPath from the command line.
         */
        public static void BuildCI()
        {
            string[] args = System.Environment.GetCommandLineArgs();
            string target = null, path = null;
            for (int i = 0; i + 1 < args.Length; i++)
            {
                if (args[i] == "-buildTarget") target = args[i + 1];
                else if (args[i] == "-customBuildPath") path = args[i + 1];
            }
            if (target == "Android") { EditorUserBuildSettings.buildAppBundle = false; Build(BuildTarget.Android, path ?? "Builds/Android/Trastazo-" + Version + ".apk"); }
            else if (target == "StandaloneWindows64") Build(BuildTarget.StandaloneWindows64, path ?? "Builds/Windows/Trastazo.exe");
            else if (target == "StandaloneLinux64") Build(BuildTarget.StandaloneLinux64, path ?? "Builds/Linux/Trastazo.x86_64");
            else { Debug.LogError("Trastazo: destino no soportado: " + target); EditorApplication.Exit(1); }
        }

        [MenuItem("Trastazo/Compilar/Linux (64 bits)")]
        public static void BuildLinux() { Build(BuildTarget.StandaloneLinux64, "Builds/Linux/Trastazo.x86_64"); }

        [MenuItem("Trastazo/Compilar/macOS")]
        public static void BuildMac() { Build(BuildTarget.StandaloneOSX, "Builds/macOS/Trastazo.app"); }
    }
}
