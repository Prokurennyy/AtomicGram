/*
 * Own: RNNoise alone takes the quiet ends of words together with the noise. Here the untouched voice is mixed back:
 * more of it while somebody speaks, less in the pauses, where there is only noise.
 * It is plain C without JNI, tools/own/voice_test.c runs it on a computer.
 */
#ifndef OWN_VOICE_H
#define OWN_VOICE_H

#include <math.h>
#include <string.h>

#define OWN_VOICE_MAX_FRAME 480

typedef struct {
    float speech;  /* share of the untouched sound while speaking */
    float pause;   /* and in the pauses */
    float mix;     /* now */
    int hold;      /* frames left after the last speech */
    float dry[OWN_VOICE_MAX_FRAME]; /* RNNoise gives its sound one frame later */
} OwnVoice;

/* level: 1 is soft, 2 is strong */
static void own_voice_init(OwnVoice *v, int level) {
    memset(v, 0, sizeof(*v));
    v->speech = level >= 2 ? 0.12f : 0.35f;
    v->pause = level >= 2 ? 0.03f : 0.10f;
    v->mix = v->speech;
}

/* in: the frame RNNoise was given, out: what it returned, probability: that somebody speaks */
static void own_voice_mix(OwnVoice *v, const float *in, float *out, int count, float probability) {
    if (count > OWN_VOICE_MAX_FRAME) return;
    if (probability > 0.35f) {
        v->hold = 30;
    } else if (v->hold > 0) {
        v->hold--;
    }
    const float target = v->hold > 0 ? v->speech : v->pause;
    /* opens at once, so that the first sound of a word is whole, and closes slowly, so that it is not heard */
    const float next = v->mix + (target - v->mix) * (target > v->mix ? 0.6f : 0.05f);
    for (int i = 0; i < count; i++) {
        const float mix = v->mix + (next - v->mix) * (float) i / (float) count;
        out[i] += (v->dry[i] - out[i]) * mix;
    }
    v->mix = next;
    memcpy(v->dry, in, sizeof(float) * (size_t) count);
}

#endif
