package com.samuel.pantalla.widgets

import androidx.compose.runtime.Composable

@Composable
fun WidgetContent(kind: WidgetKind, w: Int, h: Int) {
    when (kind) {
        WidgetKind.CLOCK -> ClockWidget(w, h)
        WidgetKind.DATE -> DateWidget(w, h)
        WidgetKind.WEATHER -> WeatherWidget(w, h)
        WidgetKind.AGENDA -> AgendaWidget(w, h)
        WidgetKind.NOTIFICATIONS -> NotificationsWidget(w, h)
        WidgetKind.MAIL -> MailWidget(w, h, MailSource.ALL)
        WidgetKind.GMAIL -> MailWidget(w, h, MailSource.GMAIL)
        WidgetKind.OUTLOOK -> MailWidget(w, h, MailSource.OUTLOOK)
        WidgetKind.MESSAGES -> MessagesWidget(w, h)
        WidgetKind.PLACES -> PlacesWidget(w, h)
        WidgetKind.MUSIC -> MusicWidget(w, h)
        WidgetKind.BATTERY -> BatteryWidget()
        WidgetKind.NOTES -> NotesWidget(w, h)
        WidgetKind.REMINDERS -> RemindersWidget(w, h)
        WidgetKind.NEXT_EVENT -> NextEventWidget(w, h)
        WidgetKind.MONTH -> MonthWidget(w, h)
        WidgetKind.WORLD_CLOCK -> WorldClockWidget(w, h)
        WidgetKind.TIMER -> TimerWidget(w, h)
        WidgetKind.STOPWATCH -> StopwatchWidget(w, h)
        WidgetKind.POMODORO -> PomodoroWidget(w, h)
        WidgetKind.SELAH -> SelahWidget(w, h)
        WidgetKind.SHORTCUTS -> ShortcutsWidget(w, h)
        WidgetKind.CALCULATOR -> CalculatorWidget(w, h)
        WidgetKind.CURRENCY -> CurrencyWidget(w, h)
        WidgetKind.CRYPTO -> CryptoWidget(w, h)
        WidgetKind.QUOTE -> QuoteWidget(w, h)
        WidgetKind.WATER -> WaterWidget(w, h)
        WidgetKind.VOLUME -> VolumeWidget(w, h)
        WidgetKind.FLASHLIGHT -> FlashlightWidget(w, h)
        WidgetKind.SYSTEM -> SystemWidget(w, h)
        WidgetKind.SPEED -> SpeedWidget(w, h)
        WidgetKind.COMPASS -> CompassWidget(w, h)
        WidgetKind.PARKING -> ParkingWidget(w, h)
        WidgetKind.CLAUDE -> ClaudeUsageWidget(w, h)
        WidgetKind.WEB -> WebWidget(w, h)
    }
}
