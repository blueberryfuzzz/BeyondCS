package com.beyond.cs.ui.saved;
import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.net.Uri;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;
import com.beyond.cs.R;
import com.beyond.cs.databinding.ItemSavedLinkBinding;
import com.beyond.cs.model.SavedLink;
import java.text.DateFormat;
public class SavedLinkAdapter extends ListAdapter<SavedLink, SavedLinkAdapter.LinkViewHolder> {
    public interface OnDeleteListener {
        void onDelete(SavedLink link);
    }
    private final OnDeleteListener deleteListener;
    private static final int[] CIRCLE_COLORS = {
            R.color.topic_prog_tint,
            R.color.topic_cyber_tint,
            R.color.topic_ai_tint,
            R.color.topic_db_tint
    };
    public SavedLinkAdapter(OnDeleteListener deleteListener) {
        super(DIFF_CALLBACK);
        this.deleteListener = deleteListener;
    }
    private static final DiffUtil.ItemCallback<SavedLink> DIFF_CALLBACK = new
            DiffUtil.ItemCallback<SavedLink>() {
                @Override
                public boolean areItemsTheSame(@NonNull SavedLink o, @NonNull SavedLink n) {
                    return o.getId() != null && o.getId().equals(n.getId());
                }
                @Override
                public boolean areContentsTheSame(@NonNull SavedLink o, @NonNull SavedLink n) {
                    return String.valueOf(o.getUrl()).equals(String.valueOf(n.getUrl()))
                            && String.valueOf(o.getTitle()).equals(String.valueOf(n.getTitle()));
                }
            };
    @NonNull
    @Override
    public LinkViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new LinkViewHolder(ItemSavedLinkBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false));
    }
    @Override
    public void onBindViewHolder(@NonNull LinkViewHolder holder, int position) {
        holder.bind(getItem(position));
    }
    class LinkViewHolder extends RecyclerView.ViewHolder {
        private final ItemSavedLinkBinding b;
        LinkViewHolder(ItemSavedLinkBinding binding) {
            super(binding.getRoot());
            this.b = binding;
        }
        void bind(SavedLink link) {
            Context ctx = b.getRoot().getContext();
            String url = link.getUrl() != null ? link.getUrl() : "";
            String host = extractHost(url);
            String letter = !host.isEmpty() ? host.substring(0, 1).toUpperCase() : "B";
            b.tvFaviconLetter.setText(letter);
            int colorRes = CIRCLE_COLORS[Math.abs(host.hashCode()) % CIRCLE_COLORS.length];
            b.tvFaviconLetter.setBackgroundTintList(
                    ColorStateList.valueOf(ContextCompat.getColor(ctx, colorRes)));
            b.tvLinkTitle.setText(!TextUtils.isEmpty(link.getTitle()) ? link.getTitle() : host);
            b.tvLinkUrl.setText(url);
            if (!TextUtils.isEmpty(link.getNote())) {
                b.tvLinkNote.setVisibility(View.VISIBLE);
                b.tvLinkNote.setText(link.getNote());
            } else {
                b.tvLinkNote.setVisibility(View.GONE);
            }
            if (link.getSavedAt() != null) {
                b.tvLinkDate.setText(DateFormat.getDateInstance(DateFormat.MEDIUM)
                        .format(link.getSavedAt().toDate()));
            }
            b.btnDelete.setOnClickListener(v -> deleteListener.onDelete(link));
            b.getRoot().setOnClickListener(v -> {
                try {
                    String safeUrl = url.startsWith("http") ? url : "https://" + url;
                    ctx.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl)));
                } catch (Exception e) {
                    Toast.makeText(ctx, R.string.err_invalid_url, Toast.LENGTH_SHORT).show();
                }
            });
        }
        private String extractHost(String url) {
            try {
                String host = Uri.parse(url).getHost();
                if (host == null) return url;
                return host.startsWith("www.") ? host.substring(4) : host;
            } catch (Exception e) {
                return url;
            }
        }
    }
}


