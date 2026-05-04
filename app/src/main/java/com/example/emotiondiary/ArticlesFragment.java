package com.example.emotiondiary;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.example.emotiondiary.entities.Article;
import com.example.emotiondiary.repository.AppRepository;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import java.util.List;

public class ArticlesFragment extends Fragment {

    private RecyclerView articlesRecyclerView;
    private ArticlesAdapter articlesAdapter;
    private AppRepository repository;
    private LinearLayout emptyState;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_articles, container, false);

        initViews(view);
        loadArticles();

        return view;
    }

    private void initViews(View view) {
        articlesRecyclerView = view.findViewById(R.id.articles_recycler_view);
        emptyState = view.findViewById(R.id.empty_state);
        FloatingActionButton fabAddArticle = view.findViewById(R.id.fab_add_article);

        // Настройка RecyclerView
        articlesRecyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        articlesAdapter = new ArticlesAdapter();
        articlesRecyclerView.setAdapter(articlesAdapter);

        // Кнопка добавления статьи
        fabAddArticle.setOnClickListener(v -> openAddArticleDialog());

        // Получаем репозиторий
        if (getActivity() != null) {
            MainApplication app = (MainApplication) getActivity().getApplicationContext();
            repository = app.getRepository();
        }
    }

    private void loadArticles() {
        if (repository != null) {
            new Thread(() -> {
                List<Article> articles = repository.getAllArticles();
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        if (articles != null && !articles.isEmpty()) {
                            articlesAdapter.setArticles(articles);
                            articlesRecyclerView.setVisibility(View.VISIBLE);
                            emptyState.setVisibility(View.GONE);
                        } else {
                            articlesRecyclerView.setVisibility(View.GONE);
                            emptyState.setVisibility(View.VISIBLE);
                        }
                    });
                }
            }).start();
        }
    }

    private void openAddArticleDialog() {
        AddArticleDialog dialog = new AddArticleDialog(new AddArticleDialog.OnArticleAddedListener() {
            @Override
            public void onArticleAdded(Article article) {
                // Сохраняем статью и обновляем список
                if (repository != null) {
                    repository.insertArticle(article);
                    loadArticles(); // Перезагружаем список
                }
            }
        });
        dialog.show(getParentFragmentManager(), "add_article_dialog");
    }
}