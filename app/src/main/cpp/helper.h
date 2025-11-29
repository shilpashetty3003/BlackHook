#pragma once

#include <string>
#include <jni.h>

FILE* (*original_fopen)(const char* filename, const char* __mode);

FILE *fake_fopen(const char *filename, const char *mode);


