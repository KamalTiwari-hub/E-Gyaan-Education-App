package com.project.egyan.adapters;

import android.app.Activity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.project.egyan.databinding.CategoryRecyclerLayoutBinding;
import com.project.egyan.models.BooksCategoryModel;
import com.project.egyan.models.BooksModel;
import com.project.egyan.utils.RandomColors;

import java.util.ArrayList;

public class BooksCategoryAdapter extends RecyclerView.Adapter<BooksCategoryAdapter.VideosViewHolder> {

    Activity mCtx;
    ArrayList<BooksCategoryModel> booksCategoryLists;
    private OnItemClickListener mListener;
    public boolean SHOW_SHIMMER = true;
    RandomColors randomColors;

    public interface OnItemClickListener {
        void onCategoryClick(BooksCategoryModel booksModel);

        void onBookClick(BooksModel booksModel);
    }

    public BooksCategoryAdapter(Activity mCtx, ArrayList<BooksCategoryModel> booksCategoryLists, OnItemClickListener listener) {
        this.mCtx = mCtx;
        this.booksCategoryLists = booksCategoryLists;
        mListener = listener;
        randomColors = new RandomColors();
    }

    @NonNull
    @Override
    public VideosViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        com.project.egyan.databinding.CategoryRecyclerLayoutBinding binding = com.project.egyan.databinding.CategoryRecyclerLayoutBinding.inflate(LayoutInflater.from(parent.getContext()),
                parent, false);
        return new VideosViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull VideosViewHolder holder, int position) {
        int randomColor = randomColors.getColor();
        holder.view.loadingLayout.setBackgroundColor(randomColor);
        if (SHOW_SHIMMER) {
            holder.view.loadingLayout.setVisibility(View.VISIBLE);
        } else {
            holder.bind(booksCategoryLists.get(position));
        }
    }

    public void filterList(ArrayList<BooksCategoryModel> list) {
        booksCategoryLists = new ArrayList<>(list);
        notifyDataSetChanged();
    }

    @Override
    public int getItemCount() {
        return SHOW_SHIMMER ? 10 : booksCategoryLists.size();
    }

    class VideosViewHolder extends RecyclerView.ViewHolder implements View.OnClickListener {

        CategoryRecyclerLayoutBinding view;
        private BooksCategoryModel currentItem;

        public VideosViewHolder(@NonNull com.project.egyan.databinding.CategoryRecyclerLayoutBinding view) {
            super(view.getRoot());
            this.view = view;
        }

        public void bind(BooksCategoryModel data) {
            view.loadingLayout.setVisibility(View.GONE);
            HomeBooksAdapter adapter = new HomeBooksAdapter(mCtx, data.getBooksModels(), new HomeBooksAdapter.OnItemClickListener() {
                @Override
                public void onItemClick(BooksModel booksModel) {
                    mListener.onBookClick(booksModel);
                }
            });
            view.booksRecyclerView.setLayoutManager(new LinearLayoutManager(mCtx, LinearLayoutManager.HORIZONTAL, false));
            view.booksRecyclerView.setAdapter(adapter);
            adapter.SHOW_SHIMMER = false;
            adapter.notifyDataSetChanged();

            view.categoryTxt.setText(data.getCategoryName());
            view.viewMoreTxt.setOnClickListener(this);

            currentItem = data;
        }

        @Override
        public void onClick(View view) {
            if (mListener != null) {
                mListener.onCategoryClick(currentItem);
            }
        }
    }
}
