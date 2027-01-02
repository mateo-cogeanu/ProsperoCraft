/* SPDX-License-Identifier: GPL-3.0-or-later */
#include <errno.h>
#include <fcntl.h>
#include <string.h>
#include <sys/stat.h>
#include <unistd.h>

// Java 17's exists0 uses F_OK, whereas the port's descriptor fallback only
// covers R_OK. For MCVR files verify an actual read-only open and file type.
// ZipFS uses W_OK for its new output JAR. Only for instance Fabric cache
// files, confirm write access with a real non-creating, non-truncating open.
// The original JAR, packaged files and other permission checks are unchanged.
int mcvr_nio_access(const char *path, int mode) {
    int result = access(path, mode);
    if (result == 0 || (mode != F_OK && mode != W_OK) || !path || path[0] != '/') return result;
    int error = errno;
    static const char *const roots[] = {"/app0/assets/java17/extra/", LTS_NIO_ROOTS};
    if (strstr(path, "/../") || !strcmp(strrchr(path, '/'), "/..")) return result;
    for (unsigned i = 0; i < sizeof roots / sizeof *roots; ++i) {
        if (strncmp(path, roots[i], strlen(roots[i]))) continue;
        if (mode == W_OK) {
            const char *instance = path + strlen(roots[i]);
            const char *game = strchr(instance, '/');
            const char cache[] = "/game/.fabric/";
            if (!strstr(roots[i], "/instances/") || !game || game == instance ||
                strncmp(game, cache, sizeof cache - 1)) return result;
        }
        int flags = mode == W_OK ? O_WRONLY : O_RDONLY;
        int fd;
        do { fd = open(path, flags | O_NONBLOCK | O_NOFOLLOW | O_CLOEXEC); }
        while (fd < 0 && errno == EINTR);
        // Files.createDirectories must see ENOENT while walking up to an
        // existing parent. Preserve genuine permission errors.
        if (fd < 0 && errno == ENOENT) return -1;
        if (fd >= 0) {
            struct stat st;
            int ok = fstat(fd, &st) == 0 && (S_ISREG(st.st_mode) || (mode == F_OK && S_ISDIR(st.st_mode)));
            if (close(fd) == 0 && ok) return 0;
        }
        break;
    }
    errno = error;
    return result;
}
