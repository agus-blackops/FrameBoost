package android.opengl;

import org.lwjgl.opengles.GLDebugMessageKHRCallback;
import org.lwjgl.opengles.KHRDebug;

/** Desktop stand-in for android.opengl.GLES31Ext (KHR_debug, core in OpenGL ES 3.2) - test harness only. */
public class GLES31Ext {
    public static final int GL_DEBUG_OUTPUT_KHR = 0x92E0, GL_DEBUG_SEVERITY_HIGH_KHR = 0x9146, GL_DEBUG_SEVERITY_MEDIUM_KHR = 0x9147,
        GL_DEBUG_SEVERITY_LOW_KHR = 0x9148, GL_DEBUG_SEVERITY_NOTIFICATION_KHR = 0x826B;

    public interface DebugProcKHR { void onMessage(int source, int type, int id, int severity, String message); }

    private static GLDebugMessageKHRCallback keep;

    public static void glDebugMessageCallbackKHR(final DebugProcKHR proc) {
        keep = GLDebugMessageKHRCallback.create((source, type, id, severity, length, message, user) ->
                proc.onMessage(source, type, id, severity, GLDebugMessageKHRCallback.getMessage(length, message)));
        KHRDebug.glDebugMessageCallbackKHR(keep, 0L);
    }
}
