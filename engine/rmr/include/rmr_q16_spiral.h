/* SPDX-License-Identifier: GPL-2.0-only
 * Shared fixed-point recurrence for the producer and MathFabric consumer.
 * Inputs are unsigned Q16.16. A fixed point is absorbing for fixed multiplier.
 * No additional externally linked symbol; standalone consumers remain valid.
 */
#ifndef RMR_Q16_SPIRAL_H
#define RMR_Q16_SPIRAL_H
#include "rmr_types.h"
static inline u32 rmr_q16_spiral_iter(u32 multiplier, u32 n) {
  u32 r = 65536u;
  for (u32 i = 0u; i < n; ++i) {
    u64 product = (u64)r * multiplier;
    u64 scaled = product >> 16u;
    u32 next = scaled > 0xffffffffULL ? 0xffffffffu : (u32)scaled;
    if (next == r) break;
    r = next;
    if (!r || (r == 0xffffffffu && multiplier >= 65536u)) break;
  }
  return r;
}
#endif
