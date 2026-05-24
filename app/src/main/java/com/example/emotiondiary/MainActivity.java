package com.example.emotiondiary;

import android.os.Bundle;
import android.view.View;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import com.google.android.material.bottomnavigation.BottomNavigationView;

public class MainActivity extends AppCompatActivity {

    private BottomNavigationView bottomNav;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        getSupportActionBar().hide();

        bottomNav = findViewById(R.id.bottom_navigation);
        bottomNav.setLabelVisibilityMode(BottomNavigationView.LABEL_VISIBILITY_LABELED);
        bottomNav.setItemHorizontalTranslationEnabled(false);

        bottomNav.setOnNavigationItemSelectedListener(item -> {
            Fragment selectedFragment = null;
            int id = item.getItemId();
            if (id == R.id.navigation_diary) selectedFragment = new DiaryFragment();
            else if (id == R.id.navigation_calendar) selectedFragment = new CalendarFragment();
            else if (id == R.id.navigation_statistics) selectedFragment = new StatisticsFragment();
            else if (id == R.id.navigation_more) selectedFragment = new MoreFragment();

            if (selectedFragment != null) {
                getSupportFragmentManager().beginTransaction()
                        .replace(R.id.fragment_container, selectedFragment)
                        .commit();
            }
            return true;
        });

        if (savedInstanceState == null) {
            getSupportFragmentManager().beginTransaction()
                    .replace(R.id.fragment_container, new DiaryFragment())
                    .commit();
        }

        // Слушатель для автоматического скрытия/показа навигации
        getSupportFragmentManager().addOnBackStackChangedListener(() -> {
            Fragment current = getSupportFragmentManager().findFragmentById(R.id.fragment_container);
            if (shouldHideNavigation(current)) {
                bottomNav.setVisibility(View.GONE);
            } else {
                bottomNav.setVisibility(View.VISIBLE);
            }
        });
    }

    private boolean shouldHideNavigation(Fragment fragment) {
        // Список фрагментов, где нижнее меню должно быть скрыто
        return fragment instanceof FullScreenImageFragment ||
                fragment instanceof BlockBusterFragment ||
                fragment instanceof TetrisFragment ||
                fragment instanceof BalloonPoppingFragment ||
                fragment instanceof RelaxationFragment;
    }

    public void setBottomNavVisibility(boolean visible) {
        if (bottomNav != null) {
            bottomNav.setVisibility(visible ? View.VISIBLE : View.GONE);
        }
    }
}