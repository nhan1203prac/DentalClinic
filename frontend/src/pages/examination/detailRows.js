// Chuyển đổi giữa dịch vụ của lượt khám và dòng đang sửa trên bảng
export const toRows = (details) => details.map((d) => ({ ...d, key: `d${d.detailId}` }))

export const toPayload = (rows) =>
  rows.map((r) => ({
    detailId: r.detailId,
    serviceId: r.detailId ? undefined : r.serviceId,
    status: r.status,
    toothNumber: r.toothNumber ?? null,
    note: r.note ?? '',
  }))
