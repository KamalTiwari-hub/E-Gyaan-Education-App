package com.project.egyan.adapters;

import static com.project.egyan.utils.Variables.TAG;

import android.app.Activity;
import android.graphics.drawable.Drawable;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.DataSource;
import com.bumptech.glide.load.engine.GlideException;
import com.bumptech.glide.request.RequestListener;
import com.bumptech.glide.request.target.Target;
import com.project.egyan.models.BooksModel;
import com.project.egyan.utils.RandomColors;
import com.project.egyan.utils.SharedPrefsManager;
import com.project.egyan.utils.Variables;

import java.util.ArrayList;

public class BooksAdapter extends RecyclerView.Adapter<BooksAdapter.VideosViewHolder> {

    Activity mCtx;
    ArrayList<BooksModel> booksModels;
    private OnItemClickListener mListener;
    public boolean SHOW_SHIMMER = true;
    RandomColors randomColors;

    public interface OnItemClickListener {
        void onItemClick(BooksModel booksModel);
    }

    public BooksAdapter(Activity mCtx, ArrayList<BooksModel> booksModels, OnItemClickListener listener) {
        this.mCtx = mCtx;
        this.booksModels = booksModels;
        mListener = listener;
        randomColors = new RandomColors();
    }

    @NonNull
    @Override
    public VideosViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        com.project.egyan.databinding.BooksRecyclerLayoutBinding binding = com.project.egyan.databinding.BooksRecyclerLayoutBinding.inflate(LayoutInflater.from(parent.getContext()),
                parent, false);
        return new VideosViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull VideosViewHolder holder, int position) {
        int randomColor = randomColors.getColor();
        holder.view.booksLayout.setBackgroundColor(randomColor);
        if (SHOW_SHIMMER) {
            holder.view.subjectTxt.setText("");
            holder.view.lockImg.setVisibility(View.GONE);
            holder.view.loading.setVisibility(View.VISIBLE);
        } else {
            if (!booksModels.get(position).getBooksImage().equals("") &&
                    booksModels.get(position).getBooksImage().contains("http")) {

                Glide.with(mCtx).load(booksModels.get(position).getBooksImage())
                        .listener(new RequestListener<Drawable>() {
                            @Override
                            public boolean onLoadFailed(@Nullable GlideException e, Object model, Target<Drawable> target, boolean isFirstResource) {
                                Log.d(TAG, "onError: " + e.getMessage());
                                return false;
                            }

                            @Override
                            public boolean onResourceReady(Drawable resource, Object model, Target<Drawable> target, DataSource dataSource, boolean isFirstResource) {
                                holder.view.loading.setVisibility(View.GONE);
                                return false;
                            }
                        }).into(holder.view.bookImage);
            }

            holder.view.subjectTxt.setText(booksModels.get(position).getBooksTitle());

            if (Variables.ENABLE_SUBSCRIPTION && booksModels.get(position).getBookType().toLowerCase().contains("paid") && !SharedPrefsManager.getIsPremiumUser(mCtx)) {
                holder.view.lockImg.setVisibility(View.VISIBLE);
            } else {
                holder.view.lockImg.setVisibility(View.GONE);
                if (mListener != null) {
                    holder.view.bookImage.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View view) {
                            mListener.onItemClick(booksModels.get(position));
                        }
                    });
                }
            }
        }
    }

    public void filterList(ArrayList<BooksModel> list) {
        booksModels = new ArrayList<>(list);
        notifyDataSetChanged();
    }

    @Override
    public int getItemCount() {
        return SHOW_SHIMMER ? 30 : booksModels.size();
    }

    class VideosViewHolder extends RecyclerView.ViewHolder {

        com.project.egyan.databinding.BooksRecyclerLayoutBinding view;

        public VideosViewHolder(@NonNull com.project.egyan.databinding.BooksRecyclerLayoutBinding view) {
            super(view.getRoot());
            this.view = view;
        }
    }
}
