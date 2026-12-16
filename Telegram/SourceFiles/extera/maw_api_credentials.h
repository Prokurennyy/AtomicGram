#pragma once

#include "config.h"

namespace Maw {

// Always our own credentials. The parent project replaced the test ones with
// the credentials of the official app, which the API terms do not allow.
inline constexpr int EffectiveApiId = ApiId;
inline constexpr const char *EffectiveApiHash = ApiHash;

} // namespace Maw
