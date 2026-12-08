export const conditionText = (c) => ({ brand_new: '全新', like_new: '九五新', good: '九成新', fair: '八成新', old: '七成及以下' })[c] || c
export const statusText = (s) => ({ on_sale: '在售', reserved: '已预订', sold: '已售出', off_shelf: '已下架' })[s] || s
export const orderStatusText = (s) => ({ pending: '待确认', confirmed: '已确认', completed: '已完成', rejected: '已拒绝', cancelled: '已取消' })[s] || s
export const reportStatusText = (s) => ({ pending: '待处理', processing: '处理中', resolved: '已处理', rejected: '已驳回' })[s] || s
