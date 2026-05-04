package com.example.emotiondiary;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.viewpager2.widget.ViewPager2;

import java.util.ArrayList;
import java.util.List;

public class FullScreenImageFragment extends Fragment {

    private static final String ARG_IMAGE_PATHS = "image_paths";
    private static final String ARG_START_POSITION = "start_position";
    private List<String> imagePaths;
    private int startPosition;

    public static FullScreenImageFragment newInstance(List<String> paths, int position) {
        FullScreenImageFragment fragment = new FullScreenImageFragment();
        Bundle args = new Bundle();
        args.putStringArrayList(ARG_IMAGE_PATHS, new ArrayList<>(paths));
        args.putInt(ARG_START_POSITION, position);
        fragment.setArguments(args);
        return fragment;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_fullscreen_image, container, false);
        ViewPager2 viewPager = view.findViewById(R.id.view_pager);
        ImageButton btnBack = view.findViewById(R.id.btn_back);

        Bundle args = getArguments();
        if (args != null) {
            imagePaths = args.getStringArrayList(ARG_IMAGE_PATHS);
            startPosition = args.getInt(ARG_START_POSITION, 0);
        }

        if (imagePaths != null) {
            FullScreenImageAdapter adapter = new FullScreenImageAdapter(imagePaths);
            viewPager.setAdapter(adapter);
            viewPager.setCurrentItem(startPosition, false);
        }

        btnBack.setOnClickListener(v -> getParentFragmentManager().popBackStack());
        return view;
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        // Восстановим навигацию при возврате (на всякий случай)
        if (getActivity() instanceof MainActivity) {
            ((MainActivity) getActivity()).setBottomNavVisibility(true);
        }
    }
}