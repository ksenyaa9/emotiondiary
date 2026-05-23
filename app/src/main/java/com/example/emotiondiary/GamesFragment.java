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

        // Существующие игры
        view.findViewById(R.id.game_block_buster).setOnClickListener(v ->
                replaceWith(new BlockBusterFragment()));
        view.findViewById(R.id.game_relax).setOnClickListener(v ->
                replaceWith(new RelaxationFragment()));
        view.findViewById(R.id.game_color_shift).setOnClickListener(v ->
                replaceWith(new ColorShiftFragment()));

        // ★ НОВАЯ ИГРА – ТЕТРИС ★
        view.findViewById(R.id.game_tetris).setOnClickListener(v ->
                replaceWith(new TetrisFragment()));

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