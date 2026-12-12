import { useState } from 'react';
import type { Dispatch, SetStateAction } from 'react';
import { Badge, Button, Cell, SelectField } from '../../components';
import { StaffRoleLabels, type StaffRole } from '../../types/enums';
import type { Employee } from '../../types/api';
import { rolesFor } from '../../utils/staff';

export const STAFF_PREVIEW = 5;

type GroupKey = StaffRole | 'OTHER';
const GROUPS: { key: GroupKey; label: string }[] = [
  { key: 'DRIVER', label: 'Tài xế' },
  { key: 'ESCORT', label: 'Áp tải' },
  { key: 'TEAM_LEADER', label: 'Trưởng nhóm' },
  { key: 'OTHER', label: 'Chưa phân loại chuyên môn' },
];

/** Chia nhân sự rảnh thành các nhóm theo chuyên môn (tài xế / áp tải / trưởng nhóm). */
export function groupStaff(list: Employee[]): Record<GroupKey, Employee[]> {
  const out: Record<GroupKey, Employee[]> = { DRIVER: [], ESCORT: [], TEAM_LEADER: [], OTHER: [] };
  for (const e of list) out[e.staffRole ?? 'OTHER'].push(e);
  return out;
}

/** Nhân sự rảnh theo từng vai trò: mặc định 5 người mỗi nhóm, có nút xem thêm; người đã chọn luôn hiển thị. */
export function AvailableStaffPicker({ staff, assign, setAssign }: { staff: Employee[]; assign: Record<number, StaffRole | ''>; setAssign: Dispatch<SetStateAction<Record<number, StaffRole | ''>>> }) {
  const [open, setOpen] = useState<Record<string, boolean>>({});
  const groups = groupStaff(staff);
  const leaderId = staff.find((person) => assign[person.userId] === 'TEAM_LEADER')?.userId;
  return (
    <div className="ir-stack" style={{ padding: '4px 16px 16px' }}>
      {GROUPS.filter((g) => groups[g.key].length > 0).map((g) => {
        const all = groups[g.key];
        const expanded = !!open[g.key];
        const shown = expanded ? all : all.filter((e, i) => i < STAFF_PREVIEW || !!assign[e.userId]);
        const hidden = all.length - shown.length;
        return (
          <section key={g.key} aria-label={g.label}>
            <h4 style={{ margin: '12px 0 4px', fontSize: 14 }}>{g.label} <Badge tone="neutral">{all.length} rảnh</Badge></h4>
            <div className="ir-stack" style={{ gap: 6 }}>
              {shown.map((e) => (
                <div key={e.userId} className="app-row" style={{ justifyContent: 'space-between', alignItems: 'center', gap: 12 }}>
                  <Cell main={e.fullName} sub={`${e.licenseNumber ? `GP ${e.licenseNumber} · ` : ''}${e.airEscortCertified ? 'Chứng chỉ hàng không · ' : ''}${e.activeAssignments} chuyến đang giao`} />
                  <div style={{ width: 200 }}>
                    <SelectField label={<span className="visually-hidden">Phân công {e.fullName}</span>} size="sm" value={assign[e.userId] ?? ''} onChange={(v) => setAssign((x) => ({ ...x, [e.userId]: v as StaffRole | '' }))} placeholder="Không phân công"
                      options={rolesFor(e.staffRole).map((r) => ({ value: r, label: StaffRoleLabels[r], disabled: r === 'TEAM_LEADER' && leaderId !== undefined && leaderId !== e.userId && assign[e.userId] !== 'TEAM_LEADER' }))} />
                  </div>
                </div>
              ))}
            </div>
            {(hidden > 0 || expanded) && all.length > STAFF_PREVIEW && (
              <Button size="sm" variant="outline" onClick={() => setOpen((o) => ({ ...o, [g.key]: !expanded }))}>
                {expanded ? 'Thu gọn' : `Xem thêm ${hidden} người rảnh`}
              </Button>
            )}
          </section>
        );
      })}
    </div>
  );
}
