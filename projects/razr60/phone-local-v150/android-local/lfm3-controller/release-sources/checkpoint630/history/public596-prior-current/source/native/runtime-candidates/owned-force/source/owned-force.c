/* Standalone app-owned leader force helper. No SDK/model code is linked. */
#define _GNU_SOURCE 1
#define _POSIX_C_SOURCE 200809L
#define _XOPEN_SOURCE 700
#include <errno.h>
#include <fcntl.h>
#include <inttypes.h>
#include <limits.h>
#include <signal.h>
#include <stdbool.h>
#include <stdint.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <sys/stat.h>
#include <sys/syscall.h>
#include <sys/types.h>
#include <time.h>
#include <unistd.h>
#include <linux/fs.h>
typedef struct { const char *path;int fd;struct stat before;unsigned char *bytes;size_t size;char digest[65]; } HeptaInput;
#include "exact/identity-hash.inc"
#include "exact/private-io.inc"
#include "exact/parent-death-guard.h"
#include "exact/owned-generation.inc"
#include "owned-force.inc"
int main(int argc,char **argv) { return hepta_owned_worker_force(argc,argv); }
