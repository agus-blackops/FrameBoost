/* Trastazo2.exe: opens the game with the Java that comes in the jre folder, without a console window. */
#include <windows.h>
#include <wchar.h>
static int fallo(const wchar_t *t) { MessageBoxW(NULL, t, L"Trastazo 2", MB_OK | MB_ICONERROR); return 1; }
int WINAPI wWinMain(HINSTANCE h, HINSTANCE p, LPWSTR args, int show) {
    static wchar_t dir[32768], java[33000], cmd[32768]; STARTUPINFOW si; PROCESS_INFORMATION pi; DWORD code = 0, n = GetModuleFileNameW(NULL, dir, 32767); (void) h; (void) p; (void) show;
    if (!n) return fallo(L"No se ha podido abrir la carpeta del juego.");
    wchar_t *q = wcsrchr(dir, L'\\'); if (q) *q = 0; SetCurrentDirectoryW(dir);
    _snwprintf(java, 32999, L"%ls\\jre\\bin\\javaw.exe", dir);
    if (GetFileAttributesW(java) == INVALID_FILE_ATTRIBUTES || GetFileAttributesW(L"Trastazo2.jar") == INVALID_FILE_ATTRIBUTES) return fallo(L"Faltan archivos del juego.\n\nDescomprime el ZIP entero en una carpeta y abre Trastazo2.exe desde ahí.");
    _snwprintf(cmd, 32767, L"\"%ls\" -Xms256m -Xmx1024m -Dorg.lwjgl.librarypath=dll -jar Trastazo2.jar %ls", java, args);
    ZeroMemory(&si, sizeof si); si.cb = sizeof si;
    if (!CreateProcessW(java, cmd, NULL, NULL, FALSE, 0, NULL, dir, &si, &pi)) return fallo(L"No se ha podido abrir el juego.\n\nDescomprime el ZIP entero y vuelve a intentarlo.");
    WaitForSingleObject(pi.hProcess, INFINITE); GetExitCodeProcess(pi.hProcess, &code); CloseHandle(pi.hProcess); CloseHandle(pi.hThread); return (int) code;
}
