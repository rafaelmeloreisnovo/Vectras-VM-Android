/* SPDX-License-Identifier: GPL-2.0-only
 * Private additive candidate for the Vectras RMR producer.
 * Exact unsigned restoring division. Denominator must be nonzero.
 * Remainder < divisor before each iteration, so doubled remainder fits u64.
 * No compiler-runtime division helper or platform dependency.
 */
#ifndef RMR_DIV_U64_U32_H
#define RMR_DIV_U64_U32_H
static inline unsigned long long rmr_div_u64_u32(unsigned long long n,
                                                 unsigned int d) {
    unsigned long long quotient = 0, remainder = 0;
    for (unsigned int i = 0; i < 64u; ++i) {
        remainder = (remainder << 1) | (n >> 63);
        n <<= 1;
        quotient <<= 1;
        if (remainder >= d) {
            remainder -= d;
            quotient |= 1;
        }
    }
    return quotient;
}
#endif
