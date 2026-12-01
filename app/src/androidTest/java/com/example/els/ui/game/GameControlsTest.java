package com.example.els.ui.game;

import android.content.Context;
import android.content.Intent;
import android.graphics.Rect;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CompoundButton;

import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.example.els.R;
import com.example.els.core.AppSettingsManager;
import com.example.els.game.GameConstants;
import com.example.els.ui.settings.SettingsActivity;

import org.junit.Test;
import org.junit.runner.RunWith;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.Espresso.pressBack;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.assertion.ViewAssertions.doesNotExist;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.isChecked;
import static androidx.test.espresso.matcher.ViewMatchers.isNotChecked;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withText;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

@RunWith(AndroidJUnit4.class)
public class GameControlsTest {
    private final Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();

    @Test
    public void nextPieceCardShowsItsEntireTitleAndGridWithoutItemMode() {
        try (ActivityScenario<GameActivity> game = launchGame()) {
            onView(withId(R.id.nextPieceView)).check(matches(isDisplayed()));
            game.onActivity(activity -> {
                View preview = activity.findViewById(R.id.nextPieceView);
                ViewGroup cardContent = (ViewGroup) preview.getParent();
                assertFullyVisible(cardContent.getChildAt(0));
                assertFullyVisible(preview);
            });
        }
    }

    @Test
    public void settingsControlPreferencesApplyToTheNextMatch() {
        boolean previousOneHanded = AppSettingsManager.isGameOneHanded(context);
        boolean previousSeparateDrop = AppSettingsManager.isGameDropSeparate(context);
        AppSettingsManager.setGameOneHanded(context, false);
        AppSettingsManager.setGameDropSeparate(context, true);
        try {
            try (ActivityScenario<SettingsActivity> settings = ActivityScenario.launch(SettingsActivity.class)) {
                settings.onActivity(activity -> {
                    View oneHanded = activity.findViewById(R.id.switchOneHanded);
                    View separateDrop = activity.findViewById(R.id.switchSeparateDrop);
                    assertTrue("设置页应提供操作偏好", oneHanded != null && separateDrop != null);
                    oneHanded.performClick();
                    separateDrop.performClick();
                });
            }
            try (ActivityScenario<GameActivity> game = launchGame()) {
                onView(withId(R.id.btnMoveLeft)).check(matches(isDisplayed()));
                game.onActivity(activity -> {
                    View left = activity.findViewById(R.id.btnMoveLeft);
                    View right = activity.findViewById(R.id.btnMoveRight);
                    assertEquals(left.getParent(), right.getParent());
                    assertEquals(View.GONE, activity.findViewById(R.id.btnHardDrop).getVisibility());
                });
                onView(withId(R.id.btnPauseGame)).perform(click());
                onView(withId(R.id.switchOneHanded)).check(matches(isChecked()));
                onView(withId(R.id.switchSeparateDrop)).check(matches(isNotChecked())).perform(click());
            }
            try (ActivityScenario<SettingsActivity> settings = ActivityScenario.launch(SettingsActivity.class)) {
                settings.onActivity(activity -> {
                    CompoundButton separateDrop = activity.findViewById(R.id.switchSeparateDrop);
                    assertTrue(separateDrop.isChecked());
                });
            }
        } finally {
            AppSettingsManager.setGameOneHanded(context, previousOneHanded);
            AppSettingsManager.setGameDropSeparate(context, previousSeparateDrop);
        }
    }

    private void assertFullyVisible(View view) {
        Rect visible = new Rect();
        assertTrue(view.getLocalVisibleRect(visible));
        assertEquals(view.getHeight(), visible.height());
        assertEquals(view.getWidth(), visible.width());
    }

    @Test
    public void movementButtonsAreAtOppositeThumbEdges() {
        try (ActivityScenario<GameActivity> game = launchGame()) {
            onView(withId(R.id.btnMoveLeft)).check(matches(isDisplayed()));
            game.onActivity(activity -> {
                int left = horizontalPosition(activity.findViewById(R.id.btnMoveLeft));
                int rotate = horizontalPosition(activity.findViewById(R.id.btnRotate));
                int drop = horizontalPosition(activity.findViewById(R.id.btnHardDrop));
                int down = horizontalPosition(activity.findViewById(R.id.btnSoftDrop));
                int right = horizontalPosition(activity.findViewById(R.id.btnMoveRight));
                assertTrue("左右移动应分别位于两端，落底与右移之间应隔一个下移键",
                        left < rotate && rotate < drop && drop < down && down < right);
            });
        }
    }

    @Test
    public void oneHandedModeKeepsBothDirectionsTogetherAndRemembersTheChosenSide() {
        boolean previousMode = AppSettingsManager.isGameOneHanded(context);
        boolean previousSide = AppSettingsManager.isGameLeftHanded(context);
        AppSettingsManager.setGameOneHanded(context, false);
        try (ActivityScenario<GameActivity> game = launchGame()) {
            onView(withId(R.id.btnPauseGame)).perform(click());
            onView(withId(R.id.switchOneHanded)).perform(click());
            onView(withId(R.id.radioGameLeftHand)).perform(click());

            game.recreate();
            onView(withId(R.id.switchOneHanded)).check(matches(isChecked()));
            onView(withId(R.id.radioGameLeftHand)).check(matches(isChecked()));
            onView(withText(R.string.resume_game)).perform(click());

            game.onActivity(activity -> {
                View left = activity.findViewById(R.id.btnMoveLeft);
                View right = activity.findViewById(R.id.btnMoveRight);
                View rotate = activity.findViewById(R.id.btnRotate);
                assertEquals(horizontalPosition(activity.findViewById(R.id.gameControlsHost)),
                        horizontalPosition(left));
                assertTrue(horizontalPosition(left) < horizontalPosition(right));
                assertTrue(horizontalPosition(right) < horizontalPosition(rotate));
            });

            onView(withId(R.id.btnPauseGame)).perform(click());
            onView(withId(R.id.switchOneHanded)).perform(click());
        } finally {
            AppSettingsManager.setGameOneHanded(context, previousMode);
            AppSettingsManager.setGameLeftHanded(context, previousSide);
        }
    }

    @Test
    public void repeatedSoftDropMovesDownWithoutLockingUntilHardDropIsPressed() {
        try (ActivityScenario<GameActivity> game = launchGame()) {
            game.onActivity(activity -> {
                Bundle before = saveState(activity);
                View down = activity.findViewById(R.id.btnSoftDrop);
                tap(down);
                tap(down);
                down.performClick();
                Bundle after = saveState(activity);
                assertEquals(3, after.getInt("state_current_row") - before.getInt("state_current_row"));
                assertEquals(0, countLockedCells(after));
            });

            onView(withId(R.id.btnHardDrop)).perform(click());
            game.onActivity(activity -> assertNotEquals(0, countLockedCells(saveState(activity))));
        }
    }

    @Test
    public void combinedDropHidesTheExtraButtonAndLocksOnlyAfterTwoTaps() {
        boolean previous = AppSettingsManager.isGameDropSeparate(context);
        AppSettingsManager.setGameDropSeparate(context, true);
        try (ActivityScenario<GameActivity> game = launchGame()) {
            onView(withId(R.id.btnPauseGame)).perform(click());
            onView(withId(R.id.switchSeparateDrop)).perform(click());
            game.recreate();
            onView(withId(R.id.switchSeparateDrop)).check(matches(isNotChecked()));
            onView(withText(R.string.resume_game)).perform(click());

            game.onActivity(activity -> {
                assertEquals(View.GONE, activity.findViewById(R.id.btnHardDrop).getVisibility());
                View down = activity.findViewById(R.id.btnSoftDrop);
                tap(down);
                assertEquals(0, countLockedCells(saveState(activity)));
                tap(down);
                assertNotEquals(0, countLockedCells(saveState(activity)));
            });
        } finally {
            AppSettingsManager.setGameDropSeparate(context, previous);
        }
    }

    @Test
    public void manualPauseSurvivesRecreationUntilPlayerResumes() {
        try (ActivityScenario<GameActivity> game = launchGame()) {
            onView(withId(R.id.btnPauseGame)).perform(click());
            onView(withText(R.string.resume_game)).check(matches(isDisplayed()));

            onView(withText(R.string.confirm_exit)).perform(click());
            onView(withText(R.string.cancel)).perform(click());
            onView(withText(R.string.resume_game)).check(matches(isDisplayed()));

            game.recreate();
            onView(withText(R.string.resume_game)).perform(click());
            onView(withText(R.string.resume_game)).check(doesNotExist());

            pressBack();
            onView(withText(R.string.resume_game)).check(matches(isDisplayed()));
        }
    }

    private ActivityScenario<GameActivity> launchGame() {
        Intent intent = new Intent(context, GameActivity.class);
        intent.putExtra(GameConstants.EXTRA_ITEM_MODE_ENABLED, false);
        return ActivityScenario.launch(intent);
    }

    private int horizontalPosition(View view) {
        int[] location = new int[2];
        view.getLocationOnScreen(location);
        return location[0];
    }

    private void tap(View view) {
        long now = SystemClock.uptimeMillis();
        float x = view.getWidth() / 2f;
        float y = view.getHeight() / 2f;
        MotionEvent down = MotionEvent.obtain(now, now, MotionEvent.ACTION_DOWN, x, y, 0);
        MotionEvent up = MotionEvent.obtain(now, now, MotionEvent.ACTION_UP, x, y, 0);
        try {
            view.dispatchTouchEvent(down);
            view.dispatchTouchEvent(up);
        } finally {
            down.recycle();
            up.recycle();
        }
    }

    private Bundle saveState(GameActivity activity) {
        Bundle state = new Bundle();
        activity.onSaveInstanceState(state);
        return state;
    }

    private int countLockedCells(Bundle state) {
        int count = 0;
        for (int cell : state.getIntArray("state_board")) {
            if (cell != 0) {
                count++;
            }
        }
        return count;
    }
}
