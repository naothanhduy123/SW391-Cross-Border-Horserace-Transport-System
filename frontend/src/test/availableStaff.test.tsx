import { describe, expect, it } from 'vitest';
import { fireEvent, render, screen, within } from '@testing-library/react';
import { useState } from 'react';
import type { Employee } from '../types/api';
import type { StaffRole } from '../types/enums';
import { AvailableStaffPicker, groupStaff } from '../features/trips/AvailableStaffPicker';

const emp = (id: number, staffRole?: StaffRole): Employee => ({ userId: id, email: `e${id}@t.vn`, fullName: `NV ${id}`, role: 'DRIVER_ESCORT', enabled: true, staffRole, airEscortCertified: false, activeAssignments: 0 });
const staff = [...Array.from({ length: 7 }, (_, i) => emp(i + 1, 'DRIVER')), emp(20, 'ESCORT'), emp(30, 'TEAM_LEADER')];

function Harness() {
  const [assign, setAssign] = useState<Record<number, StaffRole | ''>>({});
  return <AvailableStaffPicker staff={staff} assign={assign} setAssign={setAssign} />;
}

describe('AvailableStaffPicker', () => {
  it('chia nhóm theo chuyên môn', () => {
    const g = groupStaff(staff);
    expect(g.DRIVER).toHaveLength(7);
    expect(g.ESCORT).toHaveLength(1);
    expect(g.TEAM_LEADER).toHaveLength(1);
  });

  it('chỉ hiện 5 người mỗi nhóm và mở rộng bằng Xem thêm', () => {
    render(<Harness />);
    expect(screen.getByText('NV 5')).toBeInTheDocument();
    expect(screen.queryByText('NV 6')).not.toBeInTheDocument();
    fireEvent.click(screen.getByRole('button', { name: 'Xem thêm 2 người rảnh' }));
    expect(screen.getByText('NV 7')).toBeInTheDocument();
    fireEvent.click(screen.getByRole('button', { name: 'Thu gọn' }));
    expect(screen.queryByText('NV 7')).not.toBeInTheDocument();
  });

  it('chỉ cho chọn một trưởng nhóm và cho đổi sau khi bỏ phân công', () => {
    render(<Harness />);
    const escort = screen.getByRole('combobox', { name: 'Phân công NV 20' });
    const leader = screen.getByRole('combobox', { name: 'Phân công NV 30' });
    const option = within(leader).getByRole('option', { name: 'Trưởng nhóm' });
    fireEvent.change(escort, { target: { value: 'TEAM_LEADER' } });
    expect(option).toBeDisabled();
    fireEvent.change(escort, { target: { value: '' } });
    expect(option).toBeEnabled();
  });
});
