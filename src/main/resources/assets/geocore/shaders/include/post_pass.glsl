// GeoCore PostPasses: what a full-frame pass's fragment shader reads and writes (see fr.geoventure.geocore.render.PostPasses).
// Sampler0 is the run's input, texCoord the screen coordinate (0..1, origin bottom-left), PARAM(0..7) the run's
// parameters. GeoCore defines GEOCORE_POST_UBO from 1.21.11, whose pipelines take the parameters as a uniform block.
#ifdef GEOCORE_POST_UBO
layout(std140) uniform GeoCorePostPass {
    vec4 GeoCorePostParams[2];
};
#else
uniform vec4 GeoCorePostParams[2];
#endif
#define PARAM(i) GeoCorePostParams[(i) / 4][(i) % 4]

uniform sampler2D Sampler0;

in vec2 texCoord;

out vec4 fragColor;
