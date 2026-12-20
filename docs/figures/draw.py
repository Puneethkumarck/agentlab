"""Draws every figure of the READMEs as SVG.

uv run --with fonttools python docs/figures/draw.py <PatrickHand-Regular.ttf>
"""

import newsdesk
import platform_figures
import repodesk
import research

for module in (platform_figures, research, newsdesk, repodesk):
    for draw in module.FIGURES:
        draw()
