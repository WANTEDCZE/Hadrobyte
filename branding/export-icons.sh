#!/usr/bin/env bash
# SPDX-License-Identifier: MIT
# Mechanical Android exports; the unmodified generated artwork stays in this folder.
set -euo pipefail

branding_dir="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)"
project_dir="$(cd -- "$branding_dir/.." && pwd)"
source_png="$branding_dir/hadrobyte-generated-original.png"

if ! command -v magick >/dev/null 2>&1; then
    printf '%s\n' 'Install ImageMagick 7 to regenerate the committed icon exports.' >&2
    exit 1
fi
if [[ ! -f "$source_png" ]]; then
    printf '%s\n' "Missing source artwork: $source_png" >&2
    exit 1
fi

# These bounds remove only the transparent margin around the supplied 1254px image.
# No colour, shape, or painted detail is redrawn by this export script.
crop='997x953+154+195'
background='#101923'

magick "$source_png" -crop "$crop" +repage -filter Lanczos -resize 800x800 \
    -gravity center -background none -extent 1024x1024 -colorspace sRGB \
    -strip "PNG32:$branding_dir/hadrobyte-master-1024.png"

# The store asset is a full opaque square. Its host supplies any rounded mask.
magick "$source_png" -crop "$crop" +repage -filter Lanczos -resize 400x400 \
    -gravity center -background "$background" -extent 512x512 -alpha remove \
    -alpha on -colorspace sRGB -strip "PNG32:$branding_dir/hadrobyte-icon-512.png"

# Each adaptive layer is 108dp. The visible mark is 54dp wide, within the
# centred 66dp safe zone, including the food pellet. No mask is baked in.
for specification in 'mdpi 108 54' 'hdpi 162 81' 'xhdpi 216 108' \
                     'xxhdpi 324 162' 'xxxhdpi 432 216'; do
    read -r density layer_size symbol_size <<< "$specification"
    output_dir="$project_dir/app/src/main/res/mipmap-$density"
    mkdir -p -- "$output_dir"
    magick "$source_png" -crop "$crop" +repage -filter Lanczos \
        -resize "${symbol_size}x${symbol_size}" -gravity center -background none \
        -extent "${layer_size}x${layer_size}" -colorspace sRGB -strip \
        "PNG32:$output_dir/ic_launcher_foreground.png"
done

printf '%s\n' 'Exported the Hadrobyte master, store icon and five Android densities.'
