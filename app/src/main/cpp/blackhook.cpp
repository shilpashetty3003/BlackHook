#include "helper.h"
#include "hooker.h"
#include "logger.h"
#include <stdlib.h>

static HookFunType hook_func = nullptr;

char *(*original_fgets)(char *str, int n, FILE *stream);

char *fake_fgets(char *str, int n, FILE *stream) {

//    LOGI("Inside fake_fgets. Content: %s", str);

    char *result = original_fgets(str, n, stream);

    if (result == NULL) {
        return NULL;
    }

    if (strstr(str, "rwxp") != NULL) {

        LOGI("Root related content detected in fgets, bypassing.. %s", str);
        str[0] = '\0';
        return str;
    }

    return result;
}

void on_library_loaded(const char *name, void *handle) {
//    if (strstr(name, "libtool-checker.so") || strstr(name, "libtoolChecker.so")) {
//        LOGI("Trying to hook libtool Checker library :: %s", name);
//    }
}


FILE *fake_fopen(const char *filename, const char *mode) {
//    LOGI("FOpen called with FileName:: %s ", filename);
    return original_fopen(filename, mode);
}


extern "C" [[gnu::visibility("default")]] [[gnu::used]]
NativeOnModuleLoaded native_init(const NativeAPIEntries *entries) {
    hook_func = entries->hook_func;
//    hook_func((void *) fopen, (void *) fake_fopen, (void **) &original_fopen);
    hook_func((void *) fgets, (void *) fake_fgets, (void **) &original_fgets);
    return on_library_loaded;
}



