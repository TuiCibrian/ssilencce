/*
 * Hand-written stand-in for the configure-generated config.h, targeted at
 * Android (Bionic) with the NDK clang. The vendored LAME sources include
 * this file only under HAVE_CONFIG_H (see CMakeLists.txt).
 *
 * This is not generated output: it lists the headers/functions Bionic
 * provides and lets the fixed-width types come from <stdint.h>/<inttypes.h>
 * (which machine.h includes under HAVE_INTTYPES_H). The ieee754 typedefs
 * mirror the fallbacks in upstream config.h.in; without them util.h does
 * not compile. No SIZEOF_* macros are defined because the vendored sources
 * do not reference any.
 */
#ifndef LAME_ANDROID_CONFIG_H
#define LAME_ANDROID_CONFIG_H

#define STDC_HEADERS 1
#define HAVE_ERRNO_H 1
#define HAVE_FCNTL_H 1
#define HAVE_GETTIMEOFDAY 1
#define HAVE_INTTYPES_H 1
#define HAVE_LIMITS_H 1
#define HAVE_STDINT_H 1
#define HAVE_STDLIB_H 1
#define HAVE_STRING_H 1
#define HAVE_SYS_STAT_H 1
#define HAVE_SYS_TIME_H 1
#define HAVE_SYS_TYPES_H 1
#define HAVE_UNISTD_H 1

#define HAVE_INT8_T 1
#define HAVE_INT16_T 1
#define HAVE_INT32_T 1
#define HAVE_INT64_T 1
#define HAVE_UINT8_T 1
#define HAVE_UINT16_T 1
#define HAVE_UINT32_T 1
#define HAVE_UINT64_T 1

#define HAVE_STRCHR 1

typedef float ieee754_float32_t;
typedef double ieee754_float64_t;
typedef long double ieee854_float80_t;

#endif /* LAME_ANDROID_CONFIG_H */
