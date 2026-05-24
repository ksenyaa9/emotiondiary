package com.example.emotiondiary;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

public class GamesFragment extends Fragment {

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_games, container, false);

        ImageButton btnBack = view.findViewById(R.id.btn_back);
        btnBack.setOnClickListener(v -> getParentFragmentManager().popBackStack());

        // Блок-Баста
        view.findViewById(R.id.game_block_buster).setOnClickListener(v ->
                replaceWith(new BlockBusterFragment()));

        // Лопни шарик
        view.findViewById(R.id.game_balloon_popping).setOnClickListener(v ->
                replaceWith(new BalloonPoppingFragment()));

        // Тетрис – ДОБАВЛЕН
        view.findViewById(R.id.game_tetris).setOnClickListener(v ->
                replaceWith(new TetrisFragment()));

        // Расслабление
        view.findViewById(R.id.game_relax).setOnClickListener(v ->
                replaceWith(new RelaxationFragment()));

        return view;
    }

    private void replaceWith(Fragment fragment) {
        getParentFragmentManager()
                .beginTransaction()
                .replace(R.id.fragment_container, fragment)
                .addToBackStack(null)
                .commit();
    }
}