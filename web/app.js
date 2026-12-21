const API_BASE = "/api/employees";

const state = {
  employees: [],
  pendingDeleteId: null,
  searchTimer: null,
};

const els = {
  apiStatus: document.getElementById("apiStatus"),
  statTotal: document.getElementById("statTotal"),
  statActive: document.getElementById("statActive"),
  statLeaveMeta: document.getElementById("statLeaveMeta"),
  statDepts: document.getElementById("statDepts"),
  statAvgSalary: document.getElementById("statAvgSalary"),
  statPayrollMeta: document.getElementById("statPayrollMeta"),
  searchInput: document.getElementById("searchInput"),
  deptFilter: document.getElementById("deptFilter"),
  statusFilter: document.getElementById("statusFilter"),
  sortSelect: document.getElementById("sortSelect"),
  resetFiltersBtn: document.getElementById("resetFiltersBtn"),
  resultsCount: document.getElementById("resultsCount"),
  tableBody: document.getElementById("employeeTableBody"),
  exportCsvBtn: document.getElementById("exportCsvBtn"),
  openCreateBtn: document.getElementById("openCreateBtn"),
  employeeModal: document.getElementById("employeeModal"),
  modalTitle: document.getElementById("modalTitle"),
  modalSubtitle: document.getElementById("modalSubtitle"),
  closeModalBtn: document.getElementById("closeModalBtn"),
  cancelModalBtn: document.getElementById("cancelModalBtn"),
  employeeForm: document.getElementById("employeeForm"),
  formError: document.getElementById("formError"),
  empId: document.getElementById("empId"),
  fullName: document.getElementById("fullName"),
  email: document.getElementById("email"),
  phone: document.getElementById("phone"),
  department: document.getElementById("department"),
  role: document.getElementById("role"),
  location: document.getElementById("location"),
  salary: document.getElementById("salary"),
  joinDate: document.getElementById("joinDate"),
  status: document.getElementById("status"),
  submitEmployeeBtn: document.getElementById("submitEmployeeBtn"),
  deleteModal: document.getElementById("deleteModal"),
  deleteEmpName: document.getElementById("deleteEmpName"),
  deleteEmpId: document.getElementById("deleteEmpId"),
  closeDeleteBtn: document.getElementById("closeDeleteBtn"),
  cancelDeleteBtn: document.getElementById("cancelDeleteBtn"),
  confirmDeleteBtn: document.getElementById("confirmDeleteBtn"),
  toastContainer: document.getElementById("toastContainer"),
};

const inrFormatter = new Intl.NumberFormat("en-IN", {
  style: "currency",
  currency: "INR",
  maximumFractionDigits: 0,
});

function escapeHtml(value) {
  return String(value ?? "")
    .replaceAll("&", "&amp;")
    .replaceAll("<", "&lt;")
    .replaceAll(">", "&gt;")
    .replaceAll('"', "&quot;")
    .replaceAll("'", "&#39;");
}

function getInitials(name) {
  const parts = String(name ?? "").trim().split(/\s+/).filter(Boolean);
  if (parts.length === 0) return "EM";
  if (parts.length === 1) return parts[0].slice(0, 2).toUpperCase();
  return (parts[0][0] + parts[parts.length - 1][0]).toUpperCase();
}

function statusClass(status) {
  const value = String(status ?? "").toLowerCase();
  if (value === "active") return "active";
  if (value === "on leave") return "on-leave";
  return "inactive";
}

function showToast(message, type = "success") {
  const toast = document.createElement("div");
  toast.className = `toast ${type}`;
  toast.textContent = message;
  els.toastContainer.appendChild(toast);
  setTimeout(() => toast.remove(), 3400);
}

function setApiStatus(online) {
  els.apiStatus.className = `status-badge ${online ? "online" : "offline"}`;
  els.apiStatus.innerHTML = `<span class="status-dot"></span> ${online ? "API Online" : "API Offline"}`;
}

async function apiRequest(url, options = {}) {
  const response = await fetch(url, {
    headers: { "Content-Type": "application/json", ...(options.headers || {}) },
    ...options,
  });
  const text = await response.text();
  const data = text ? JSON.parse(text) : null;
  if (!response.ok) {
    throw new Error(data?.error || `Request failed with status ${response.status}`);
  }
  return data;
}

async function loadStats() {
  const stats = await apiRequest(`${API_BASE}/stats`);
  els.statTotal.textContent = stats.totalEmployees;
  els.statActive.textContent = stats.activeEmployees;
  els.statLeaveMeta.textContent = `${stats.onLeaveEmployees} on leave · ${stats.inactiveEmployees} inactive`;
  els.statDepts.textContent = stats.departmentCount;
  els.statAvgSalary.textContent = inrFormatter.format(stats.averageSalary || 0);
  els.statPayrollMeta.textContent = `Annual payroll: ${inrFormatter.format(stats.totalPayroll || 0)}`;
}

async function loadEmployees() {
  const [sortBy, sortDir] = els.sortSelect.value.split(":");
  const params = new URLSearchParams();
  if (els.searchInput.value.trim()) params.set("search", els.searchInput.value.trim());
  if (els.deptFilter.value !== "All") params.set("department", els.deptFilter.value);
  if (els.statusFilter.value !== "All") params.set("status", els.statusFilter.value);
  params.set("sortBy", sortBy);
  params.set("sortDir", sortDir);

  const employees = await apiRequest(`${API_BASE}?${params.toString()}`);
  state.employees = employees;
  renderTable(employees);
}

async function refreshAll() {
  try {
    await Promise.all([loadEmployees(), loadStats()]);
    setApiStatus(true);
  } catch (err) {
    setApiStatus(false);
    els.tableBody.innerHTML = `<tr><td colspan="9" class="empty-cell">Unable to reach API: ${escapeHtml(err.message)}</td></tr>`;
    showToast(err.message, "error");
  }
}

function renderTable(employees) {
  const count = employees.length;
  els.resultsCount.textContent = `Showing ${count} ${count === 1 ? "employee" : "employees"}`;

  if (count === 0) {
    els.tableBody.innerHTML = `
      <tr>
        <td colspan="9" class="empty-cell">
          No employees match the current filters. Try clearing filters or registering a new employee.
        </td>
      </tr>
    `;
    return;
  }

  els.tableBody.innerHTML = employees
    .map(
      (emp) => `
      <tr>
        <td><span class="emp-id">${escapeHtml(emp.id)}</span></td>
        <td>
          <div class="emp-cell">
            <div class="avatar" aria-hidden="true">${escapeHtml(getInitials(emp.fullName))}</div>
            <div>
              <div class="emp-name">${escapeHtml(emp.fullName)}</div>
              <div class="emp-email">${escapeHtml(emp.email)}</div>
            </div>
          </div>
        </td>
        <td><span class="dept-chip">${escapeHtml(emp.department)}</span></td>
        <td>${escapeHtml(emp.role)}</td>
        <td>${escapeHtml(emp.location || "Remote")}</td>
        <td>${inrFormatter.format(emp.salary || 0)}</td>
        <td>${escapeHtml(emp.joinDate || "-")}</td>
        <td>
          <span class="status-pill ${statusClass(emp.status)}">${escapeHtml(emp.status)}</span>
        </td>
        <td class="col-actions">
          <div class="row-actions">
            <button class="btn btn-sm btn-edit" type="button" data-action="edit" data-id="${escapeHtml(emp.id)}">Edit</button>
            <button class="btn btn-sm btn-delete" type="button" data-action="delete" data-id="${escapeHtml(emp.id)}">Delete</button>
          </div>
        </td>
      </tr>`
    )
    .join("");
}

function openCreateModal() {
  els.employeeForm.reset();
  els.empId.value = "";
  els.joinDate.value = new Date().toISOString().slice(0, 10);
  els.status.value = "Active";
  els.formError.classList.add("hidden");
  els.modalTitle.textContent = "Register Employee";
  els.modalSubtitle.textContent = "Add a new team member to the directory.";
  els.submitEmployeeBtn.textContent = "Register Employee";
  els.employeeModal.classList.remove("hidden");
  els.fullName.focus();
}

function openEditModal(employee) {
  els.empId.value = employee.id;
  els.fullName.value = employee.fullName;
  els.email.value = employee.email;
  els.phone.value = employee.phone || "";
  els.department.value = employee.department;
  els.role.value = employee.role;
  els.location.value = employee.location || "";
  els.salary.value = employee.salary;
  els.joinDate.value = employee.joinDate || "";
  els.status.value = employee.status || "Active";
  els.formError.classList.add("hidden");
  els.modalTitle.textContent = `Edit Employee (${employee.id})`;
  els.modalSubtitle.textContent = "Update employee details and save changes.";
  els.submitEmployeeBtn.textContent = "Save Changes";
  els.employeeModal.classList.remove("hidden");
  els.fullName.focus();
}

function closeEmployeeModal() {
  els.employeeModal.classList.add("hidden");
}

function openDeleteModal(employee) {
  state.pendingDeleteId = employee.id;
  els.deleteEmpName.textContent = employee.fullName;
  els.deleteEmpId.textContent = employee.id;
  els.deleteModal.classList.remove("hidden");
}

function closeDeleteModal() {
  state.pendingDeleteId = null;
  els.deleteModal.classList.add("hidden");
}

async function handleFormSubmit(event) {
  event.preventDefault();
  els.formError.classList.add("hidden");

  const payload = {
    fullName: els.fullName.value.trim(),
    email: els.email.value.trim(),
    phone: els.phone.value.trim(),
    department: els.department.value,
    role: els.role.value.trim(),
    location: els.location.value.trim(),
    salary: Number(els.salary.value),
    joinDate: els.joinDate.value,
    status: els.status.value,
  };

  const editingId = els.empId.value;
  els.submitEmployeeBtn.disabled = true;

  try {
    if (editingId) {
      await apiRequest(`${API_BASE}/${encodeURIComponent(editingId)}`, {
        method: "PUT",
        body: JSON.stringify(payload),
      });
      showToast(`Updated ${payload.fullName} (${editingId}).`);
    } else {
      const created = await apiRequest(API_BASE, {
        method: "POST",
        body: JSON.stringify(payload),
      });
      showToast(`Registered ${created.fullName} (${created.id}).`);
    }
    closeEmployeeModal();
    await refreshAll();
  } catch (err) {
    els.formError.textContent = err.message;
    els.formError.classList.remove("hidden");
  } finally {
    els.submitEmployeeBtn.disabled = false;
  }
}

async function handleConfirmDelete() {
  const id = state.pendingDeleteId;
  if (!id) return;
  els.confirmDeleteBtn.disabled = true;
  try {
    await apiRequest(`${API_BASE}/${encodeURIComponent(id)}`, { method: "DELETE" });
    showToast(`Deleted employee ${id}.`);
    closeDeleteModal();
    await refreshAll();
  } catch (err) {
    showToast(err.message, "error");
  } finally {
    els.confirmDeleteBtn.disabled = false;
  }
}

function csvCell(value) {
  const text = String(value ?? "");
  if (/[",\n\r]/.test(text)) {
    return `"${text.replaceAll('"', '""')}"`;
  }
  return text;
}

function exportEmployeesCsv() {
  if (!state.employees.length) {
    showToast("No employee records to export.", "error");
    return;
  }
  const headers = [
    "ID",
    "Full Name",
    "Email",
    "Phone",
    "Department",
    "Role",
    "Salary (INR)",
    "Status",
    "Join Date",
    "Location",
  ];
  const rows = state.employees.map((e) => [
    e.id,
    e.fullName,
    e.email,
    e.phone,
    e.department,
    e.role,
    e.salary,
    e.status,
    e.joinDate,
    e.location,
  ]);
  const csv = [headers, ...rows].map((row) => row.map(csvCell).join(",")).join("\r\n");
  const blob = new Blob([csv], { type: "text/csv;charset=utf-8;" });
  const url = URL.createObjectURL(blob);
  const link = document.createElement("a");
  link.href = url;
  link.download = `employees-${new Date().toISOString().slice(0, 10)}.csv`;
  document.body.appendChild(link);
  link.click();
  link.remove();
  URL.revokeObjectURL(url);
  showToast(`Exported ${state.employees.length} employee record(s) to CSV.`);
}

function wireEvents() {
  els.exportCsvBtn.addEventListener("click", exportEmployeesCsv);
  els.openCreateBtn.addEventListener("click", openCreateModal);
  els.closeModalBtn.addEventListener("click", closeEmployeeModal);
  els.cancelModalBtn.addEventListener("click", closeEmployeeModal);
  els.employeeForm.addEventListener("submit", handleFormSubmit);

  els.closeDeleteBtn.addEventListener("click", closeDeleteModal);
  els.cancelDeleteBtn.addEventListener("click", closeDeleteModal);
  els.confirmDeleteBtn.addEventListener("click", handleConfirmDelete);

  els.searchInput.addEventListener("input", () => {
    clearTimeout(state.searchTimer);
    state.searchTimer = setTimeout(loadEmployees, 180);
  });

  els.deptFilter.addEventListener("change", loadEmployees);
  els.statusFilter.addEventListener("change", loadEmployees);
  els.sortSelect.addEventListener("change", loadEmployees);

  els.resetFiltersBtn.addEventListener("click", () => {
    els.searchInput.value = "";
    els.deptFilter.value = "All";
    els.statusFilter.value = "All";
    els.sortSelect.value = "id:asc";
    loadEmployees();
  });

  els.tableBody.addEventListener("click", (event) => {
    const button = event.target.closest("button[data-action]");
    if (!button) return;
    const id = button.dataset.id;
    const employee = state.employees.find((item) => item.id === id);
    if (!employee) return;
    if (button.dataset.action === "edit") {
      openEditModal(employee);
    } else if (button.dataset.action === "delete") {
      openDeleteModal(employee);
    }
  });

  window.addEventListener("keydown", (event) => {
    if (event.key === "Escape") {
      closeEmployeeModal();
      closeDeleteModal();
    }
  });

  els.employeeModal.addEventListener("click", (event) => {
    if (event.target === els.employeeModal) closeEmployeeModal();
  });

  els.deleteModal.addEventListener("click", (event) => {
    if (event.target === els.deleteModal) closeDeleteModal();
  });
}

wireEvents();
refreshAll();
