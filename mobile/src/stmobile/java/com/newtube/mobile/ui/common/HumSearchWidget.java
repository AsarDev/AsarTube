package com.newtube.mobile.ui.common;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;

import com.liskovsoft.smartyoutubetv2.tv.R;
import com.newtube.mobile.ui.search.MobileSearchActivity;

/** Home-screen widget that launches AsarTube straight into Hum to search. */
public final class HumSearchWidget extends AppWidgetProvider {
    @Override
    public void onUpdate(Context context, AppWidgetManager manager, int[] ids) {
        for (int id : ids) {
            RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget_hum_search);
            Intent intent = new Intent(context, MobileSearchActivity.class)
                    .putExtra(MobileSearchActivity.EXTRA_START_HUM, true)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            PendingIntent pending = PendingIntent.getActivity(
                    context, 637, intent,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            views.setOnClickPendingIntent(R.id.widget_hum_root, pending);
            manager.updateAppWidget(id, views);
        }
    }
}
