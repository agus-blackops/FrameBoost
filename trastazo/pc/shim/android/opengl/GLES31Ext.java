package android.opengl;

/** Desktop stand-in for android.opengl.GLES31Ext: stubs so the shared GPU code compiles on PC. */
public class GLES31Ext {
    public static final int GL_DEBUG_OUTPUT_KHR = 0x92E0, GL_DEBUG_SEVERITY_HIGH_KHR = 0x9146, GL_DEBUG_SEVERITY_MEDIUM_KHR = 0x9147,
        GL_DEBUG_SEVERITY_LOW_KHR = 0x9148, GL_DEBUG_SEVERITY_NOTIFICATION_KHR = 0x826B;

    public interface DebugProcKHR { void onMessage(int source, int type, int id, int severity, String message); }

    public static void glDebugMessageCallbackKHR(DebugProcKHR proc) { }
}
