package com.project.egyan.adapters;

import android.content.Context;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.project.egyan.databinding.ChaptersRecyclerLayoutBinding;
import com.project.egyan.models.ChaptersModel;
import com.project.egyan.utils.RandomColors;

import java.util.ArrayList;

public class ChaptersAdapter extends RecyclerView.Adapter<ChaptersAdapter.VideosViewHolder> {

    Context mCtx;
    ArrayList<ChaptersModel> chaptersList;
    private OnItemClickListener mListener;
    public boolean SHOW_SHIMMER = true;
    public static final String TAG = "MyTag";
    RandomColors randomColors;

    public interface OnItemClickListener {
        void onItemClicked(ChaptersModel chaptersModel);

        void onShareClicked(ChaptersModel chaptersModel);

        void onDownloadClicked(ChaptersModel chaptersModel);

        void onPdfClicked(ChaptersModel chaptersModel);

        void menuBtnClicked(ChaptersModel chaptersModel, View view);
    }

    public ChaptersAdapter(Context mCtx, ArrayList<ChaptersModel> chaptersList, OnItemClickListener listener) {
        this.mCtx = mCtx;
        this.chaptersList = chaptersList;
        mListener = listener;
        randomColors = new RandomColors();
    }

    @NonNull
    @Override
    public VideosViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ChaptersRecyclerLayoutBinding binding = ChaptersRecyclerLayoutBinding.inflate(LayoutInflater.from(parent.getContext()),
                parent, false);
        return new VideosViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull VideosViewHolder holder, int position) {
        int randomColor = randomColors.getColor();
        holder.view.bookIcon.setTint(randomColor);
        holder.view.menuIcon.setTint(randomColor);
        holder.view.loading.setBackgroundColor(randomColor);
        if (SHOW_SHIMMER) {
            holder.view.loading.setVisibility(View.VISIBLE);
            holder.view.countTxt.setVisibility(View.GONE);
        } else {
            holder.view.countTxt.setVisibility(View.VISIBLE);
            holder.view.loading.setVisibility(View.GONE);
            holder.view.titleText.setText(chaptersList.get(position).getChapterTitle());
            holder.view.countTxt.setText(String.valueOf((position + 1)));
            if (mListener != null) {
                holder.view.mainContainer.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View view) {
                        mListener.onItemClicked(chaptersList.get(position));
                    }
                });
                holder.view.menuIcon.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View view) {
                        mListener.menuBtnClicked(chaptersList.get(position), view);
                    }
                });
            }
        }
    }

    public void filterList(ArrayList<ChaptersModel> list) {
        chaptersList = new ArrayList<>(list);
        notifyDataSetChanged();
    }

    @Override
    public int getItemCount() {
        return SHOW_SHIMMER ? 10 : chaptersList.size();
    }

    class VideosViewHolder extends RecyclerView.ViewHolder {

        ChaptersRecyclerLayoutBinding view;

        public VideosViewHolder(@NonNull ChaptersRecyclerLayoutBinding view) {
            super(view.getRoot());
            this.view = view;
        }
    }
}
