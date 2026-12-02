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
    }
}
