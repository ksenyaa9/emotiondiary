package com.example.emotiondiary;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

public class GamesFragment extends Fragment {

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_games, container, false);

        // Кнопка назад
        ImageButton btnBack = view.findViewById(R.id.btn_back);
        btnBack.setOnClickListener(v -> {
            if (getParentFragmentManager() != null) {
                getParentFragmentManager().popBackStack();
            }
        });

        // Игра "Блок-Баста"
        LinearLayout gameBlockBuster = view.findViewById(R.id.game_block_buster);
        gameBlockBuster.setOnClickListener(v -> {
            BlockBusterFragment fragment = new BlockBusterFragment();
            getParentFragmentManager()
                    .beginTransaction()
                    .replace(R.id.fragment_container, fragment)
                    .addToBackStack("games_to_block_buster")
                    .commit();
        });

        // Игра "Расслабление" – теперь открывает RelaxationFragment
        LinearLayout gameRelax = view.findViewById(R.id.game_relax);
        gameRelax.setOnClickListener(v -> {
            RelaxationFragment fragment = new RelaxationFragment();
            getParentFragmentManager()
                    .beginTransaction()
                    .replace(R.id.fragment_container, fragment)
                    .addToBackStack("games_to_relaxation")
                    .commit();
        });

        return view;
    }
}