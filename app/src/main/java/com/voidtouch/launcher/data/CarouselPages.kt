package com.voidtouch.launcher.data

/** Páginas do carrossel do topo da home. */
enum class CarouselPage { Time, Day, Music, Agenda }

object CarouselPages {
    /** A página de música só entra no fluxo enquanto algo está tocando. */
    fun visible(musicPlaying: Boolean): List<CarouselPage> =
        if (musicPlaying) CarouselPage.entries else CarouselPage.entries - CarouselPage.Music
}
