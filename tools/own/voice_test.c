/* Raw 48 kHz mono s16 in and out: voice_test LEVEL < in > out. 0 is RNNoise alone, 1 soft, 2 strong.
 * gcc -O2 -I TMessagesProj/jni -I TMessagesProj/jni/voip/rnnoise/include tools/own/voice_test.c TMessagesProj/jni/voip/rnnoise/src/(all).c -lm */
#include <stdint.h>
#include <stdio.h>
#include <stdlib.h>
#include "rnnoise.h"
#include "own_voice.h"
int main(int argc, char **argv) {
    const int level = argc > 1 ? atoi(argv[1]) : 1;
    DenoiseState *st = rnnoise_create(NULL);
    OwnVoice v; own_voice_init(&v, level);
    int16_t s[480]; float in[480], out[480];
    while (fread(s, 2, 480, stdin) == 480) {
        for (int i = 0; i < 480; i++) in[i] = s[i];
        const float p = rnnoise_process_frame(st, out, in);
        if (level > 0) own_voice_mix(&v, in, out, 480, p);
        for (int i = 0; i < 480; i++) s[i] = (int16_t) lrintf(fmaxf(-32768, fminf(32767, out[i])));
        fwrite(s, 2, 480, stdout);
    }
    return 0;
}
