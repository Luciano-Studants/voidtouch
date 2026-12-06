package com.voidtouch.launcher.data

import org.junit.Assert.assertEquals
import org.junit.Test

class CarouselPagesTest {
    @Test fun musicHiddenWhenNothingPlays() {
        assertEquals(listOf(CarouselPage.Time, CarouselPage.Day, CarouselPage.Agenda), CarouselPages.visible(false))
    }

    @Test fun musicBackBetweenDayAndAgendaWhenPlaying() {
        assertEquals(
            listOf(CarouselPage.Time, CarouselPage.Day, CarouselPage.Music, CarouselPage.Agenda),
            CarouselPages.visible(true),
        )
    }
}
