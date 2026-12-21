#ifndef HEPTA_GENIEX013_SELECTED_H
#define HEPTA_GENIEX013_SELECTED_H
#if defined(HEPTA_GENIEX013_MM_SELECT) && HEPTA_GENIEX013_MM_SELECT != 2
#error "Compiler and candidate engine selection disagree"
#endif
#ifndef HEPTA_GENIEX013_MM_SELECT
#define HEPTA_GENIEX013_MM_SELECT 2
#endif
#endif
