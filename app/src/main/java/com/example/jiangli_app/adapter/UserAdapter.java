package com.example.jiangli_app.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.example.jiangli_app.R;
import com.example.jiangli_app.model.User;

import java.util.ArrayList;
import java.util.List;

/**
 * 用户列表 RecyclerView 适配器（支持搜索与角色筛选）
 */
public class UserAdapter extends ListAdapter<User, UserAdapter.ViewHolder> {

    private final User currentUser;
    private final OnUserActionListener listener;

    private List<User> fullList = new ArrayList<>();
    private String searchQuery = "";
    private String roleFilter = ""; // "" = 全部, "admin", "teacher", "student"

    public interface OnUserActionListener {
        void onEdit(User user, int position);
        void onDelete(User user, int position);
        void onRequestEdit(User user, int position);
        void onRequestDelete(User user, int position);
    }

    public UserAdapter(User currentUser, OnUserActionListener listener) {
        super(DIFF_CALLBACK);
        this.currentUser = currentUser;
        this.listener = listener;
    }

    private static final DiffUtil.ItemCallback<User> DIFF_CALLBACK =
            new DiffUtil.ItemCallback<User>() {
                @Override
                public boolean areItemsTheSame(@NonNull User oldItem, @NonNull User newItem) {
                    return oldItem.getId() == newItem.getId();
                }

                @Override
                public boolean areContentsTheSame(@NonNull User oldItem, @NonNull User newItem) {
                    return oldItem.getUsername().equals(newItem.getUsername())
                            && oldItem.getRole().equals(newItem.getRole())
                            && oldItem.getGender().equals(newItem.getGender());
                }
            };

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_user, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        User user = getItem(position);
        holder.tvUsername.setText(user.getUsername());
        holder.tvRoleBadge.setText(user.getRoleDisplay());
        holder.tvSub.setText("性别：" + user.getGender() + " | " + user.getCreatedAt());

        boolean isOwner = currentUser.getId() == user.getId();
        boolean canManage = currentUser.isAdmin();

        holder.btnEdit.setOnClickListener(v -> {
            if (listener == null) return;
            if (canManage || isOwner) {
                listener.onEdit(user, holder.getAdapterPosition());
            } else {
                listener.onRequestEdit(user, holder.getAdapterPosition());
            }
        });

        holder.btnDelete.setOnClickListener(v -> {
            if (listener == null) return;
            if (canManage || isOwner) {
                listener.onDelete(user, holder.getAdapterPosition());
            } else {
                listener.onRequestDelete(user, holder.getAdapterPosition());
            }
        });
    }

    /** 设置完整数据并应用当前筛选 */
    public void setData(List<User> users) {
        fullList = new ArrayList<>(users);
        applyFilters();
    }

    /** 搜索过滤 */
    public void setSearchQuery(String query) {
        this.searchQuery = query != null ? query.trim().toLowerCase() : "";
        applyFilters();
    }

    /** 角色过滤 */
    public void setRoleFilter(String role) {
        this.roleFilter = role != null ? role : "";
        applyFilters();
    }

    private void applyFilters() {
        List<User> filtered = new ArrayList<>();
        for (User user : fullList) {
            if (!searchQuery.isEmpty()
                    && !user.getUsername().toLowerCase().contains(searchQuery)) {
                continue;
            }
            if (!roleFilter.isEmpty() && !user.getRole().equals(roleFilter)) {
                continue;
            }
            filtered.add(user);
        }
        submitList(filtered);
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvUsername, tvRoleBadge, tvSub;
        Button btnEdit, btnDelete;

        ViewHolder(View itemView) {
            super(itemView);
            tvUsername = itemView.findViewById(R.id.tvItemUsername);
            tvRoleBadge = itemView.findViewById(R.id.tvItemRoleBadge);
            tvSub = itemView.findViewById(R.id.tvItemSub);
            btnEdit = itemView.findViewById(R.id.btnItemEdit);
            btnDelete = itemView.findViewById(R.id.btnItemDelete);
        }
    }
}
