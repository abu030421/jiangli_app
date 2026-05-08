package com.example.jiangli_app.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.example.jiangli_app.R;
import com.example.jiangli_app.model.Request;

import java.util.List;

/**
 * 申请列表适配器
 */
public class RequestAdapter extends BaseAdapter {

    private final Context context;
    private final List<Request> requests;
    private final boolean isAdminView; // 管理员视图才显示审批按钮
    private final OnApprovalListener listener;

    public interface OnApprovalListener {
        void onApprove(Request req, int position);
        void onReject(Request req, int position);
    }

    public RequestAdapter(Context context, List<Request> requests,
                          boolean isAdminView, OnApprovalListener listener) {
        this.context = context;
        this.requests = requests;
        this.isAdminView = isAdminView;
        this.listener = listener;
    }

    @Override
    public int getCount() { return requests.size(); }

    @Override
    public Request getItem(int position) { return requests.get(position); }

    @Override
    public long getItemId(int position) { return requests.get(position).getId(); }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        ViewHolder holder;
        if (convertView == null) {
            convertView = LayoutInflater.from(context)
                    .inflate(R.layout.item_request, parent, false);
            holder = new ViewHolder();
            holder.tvType = convertView.findViewById(R.id.tvReqType);
            holder.tvStatus = convertView.findViewById(R.id.tvReqStatus);
            holder.tvDetail = convertView.findViewById(R.id.tvReqDetail);
            holder.layoutActions = convertView.findViewById(R.id.layoutApprovalActions);
            holder.btnApprove = convertView.findViewById(R.id.btnApprove);
            holder.btnReject = convertView.findViewById(R.id.btnReject);
            convertView.setTag(holder);
        } else {
            holder = (ViewHolder) convertView.getTag();
        }

        Request req = getItem(position);
        holder.tvType.setText(req.getTypeDisplay() + (req.getTargetUserName() != null
                && !req.getTargetUserName().isEmpty() ? " — " + req.getTargetUserName() : ""));
        holder.tvStatus.setText(req.getStatusDisplay());

        StringBuilder detail = new StringBuilder();
        detail.append("申请人：").append(req.getRequesterName());
        if (Request.TYPE_EDIT.equals(req.getRequestType()) && req.getNewUsername() != null) {
            detail.append(" | 新用户名：").append(req.getNewUsername());
        }
        detail.append(" | ").append(req.getCreatedAt());
        holder.tvDetail.setText(detail.toString());

        // 待审批 + 管理员视图 → 显示审批按钮
        if (isAdminView && Request.STATUS_PENDING.equals(req.getStatus())) {
            holder.layoutActions.setVisibility(View.VISIBLE);
            holder.btnApprove.setOnClickListener(v -> {
                if (listener != null) listener.onApprove(req, position);
            });
            holder.btnReject.setOnClickListener(v -> {
                if (listener != null) listener.onReject(req, position);
            });
        } else {
            holder.layoutActions.setVisibility(View.GONE);
        }

        return convertView;
    }

    public void updateData(List<Request> newData) {
        requests.clear();
        requests.addAll(newData);
        notifyDataSetChanged();
    }

    private static class ViewHolder {
        TextView tvType, tvStatus, tvDetail;
        LinearLayout layoutActions;
        Button btnApprove, btnReject;
    }
}
