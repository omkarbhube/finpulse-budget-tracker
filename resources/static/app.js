/* =============================================================================
 * FinPulse — dashboard client
 * Vanilla JS + fetch() against the Spring Boot REST API.
 * ========================================================================== */

const EXPENSE_CATEGORIES = ['FOOD', 'RENT', 'TRAVEL', 'SHOPPING', 'ENTERTAINMENT', 'UTILITIES', 'HEALTH', 'OTHER'];
const SUBSCRIPTION_CATEGORIES = ['STREAMING', 'MUSIC', 'CLOUD', 'FITNESS', 'SOFTWARE', 'OTHER'];

const CATEGORY_COLORS = {
    FOOD: '#10b981',
    RENT: '#6366f1',
    TRAVEL: '#f59e0b',
    SHOPPING: '#ec4899',
    ENTERTAINMENT: '#8b5cf6',
    UTILITIES: '#0ea5e9',
    HEALTH: '#ef4444',
    OTHER: '#64748b'
};

const GRADE_STYLE = {
    EXCELLENT: { color: '#10b981', badge: 'badge-emerald' },
    HEALTHY: { color: '#22c55e', badge: 'badge-emerald' },
    AT_RISK: { color: '#f59e0b', badge: 'badge-amber' },
    CRITICAL: { color: '#ef4444', badge: 'badge-rose' }
};

const state = {
    month: '',
    dashboard: null,
    expenses: [],
    subscriptions: [],
    budget: null,
    expenseFilter: 'ALL'
};

const charts = { gauge: null, bar: null, donut: null };

/* ----------------------------------------------------------------------- utils */

const $ = (id) => document.getElementById(id);

function toMonthString(date) {
    return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}`;
}

function toDateString(date) {
    return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}-${String(date.getDate()).padStart(2, '0')}`;
}

function formatINR(value, withDecimals = false) {
    const n = Number(value || 0);
    return '₹' + new Intl.NumberFormat('en-IN', {
        minimumFractionDigits: withDecimals ? 2 : 0,
        maximumFractionDigits: withDecimals ? 2 : 0
    }).format(n);
}

function formatAxis(value) {
    const n = Number(value || 0);
    if (n >= 100000) return '₹' + (n / 100000).toFixed(1) + 'L';
    if (n >= 1000) return '₹' + Math.round(n / 1000) + 'k';
    return '₹' + n;
}

function escapeHtml(text) {
    return String(text == null ? '' : text)
        .replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;')
        .replace(/"/g, '&quot;').replace(/'/g, '&#39;');
}

function prettyEnum(value) {
    return String(value || '').toLowerCase().replace(/_/g, ' ').replace(/\b\w/g, (c) => c.toUpperCase());
}

function shortDate(iso) {
    if (!iso) return '—';
    const [y, m, d] = iso.split('-');
    const months = ['Jan', 'Feb', 'Mar', 'Apr', 'May', 'Jun', 'Jul', 'Aug', 'Sep', 'Oct', 'Nov', 'Dec'];
    return `${d} ${months[Number(m) - 1]}`;
}

async function api(path, options = {}) {
    const response = await fetch(path, {
        headers: { 'Content-Type': 'application/json' },
        ...options
    });
    if (response.status === 204) return null;
    const text = await response.text();
    const data = text ? JSON.parse(text) : null;
    if (!response.ok) {
        const message = data && (data.message || data.error) ? data.message : `Request failed (${response.status})`;
        throw new Error(message);
    }
    return data;
}

let toastTimer = null;
function toast(message, type = 'success') {
    const node = $('toast');
    node.textContent = message;
    node.className = 'toast ' + (type === 'error' ? 'toast-error' : 'toast-success');
    clearTimeout(toastTimer);
    toastTimer = setTimeout(() => node.classList.add('hidden'), 3200);
}

/* ----------------------------------------------------------------------- boot */

document.addEventListener('DOMContentLoaded', () => {
    state.month = toMonthString(new Date());
    $('monthSelector').value = state.month;
    populateSelects();
    bindEvents();
    refresh();
});

function populateSelects() {
    const expenseSelect = $('expenseForm').querySelector('[name="category"]');
    expenseSelect.innerHTML = EXPENSE_CATEGORIES.map((c) => `<option value="${c}">${prettyEnum(c)}</option>`).join('');

    const subSelect = $('subscriptionForm').querySelector('[name="category"]');
    subSelect.innerHTML = SUBSCRIPTION_CATEGORIES.map((c) => `<option value="${c}">${prettyEnum(c)}</option>`).join('');

    const filter = $('categoryFilter');
    filter.innerHTML = '<option value="ALL">All categories</option>'
        + EXPENSE_CATEGORIES.map((c) => `<option value="${c}">${prettyEnum(c)}</option>`).join('');
}

function bindEvents() {
    $('monthSelector').addEventListener('change', (event) => {
        state.month = event.target.value || state.month;
        refresh();
    });

    $('btnAddExpense').addEventListener('click', openExpenseModal);
    $('btnAddSubscription').addEventListener('click', openSubscriptionModal);
    $('btnEditBudget').addEventListener('click', openBudgetModal);

    $('categoryFilter').addEventListener('change', (event) => {
        state.expenseFilter = event.target.value;
        renderExpenses();
    });

    $('expenseForm').addEventListener('submit', submitExpense);
    $('subscriptionForm').addEventListener('submit', submitSubscription);
    $('budgetForm').addEventListener('submit', submitBudget);

    document.querySelectorAll('[data-close]').forEach((button) => {
        button.addEventListener('click', () => closeModal(button.dataset.close));
    });

    document.querySelectorAll('.modal-overlay').forEach((overlay) => {
        overlay.addEventListener('click', (event) => {
            if (event.target === overlay) closeModal(overlay.id);
        });
    });

    document.addEventListener('keydown', (event) => {
        if (event.key === 'Escape') {
            document.querySelectorAll('.modal-overlay').forEach((overlay) => closeModal(overlay.id));
        }
    });
}

/* ----------------------------------------------------------------------- data */

async function refresh() {
    try {
        const month = encodeURIComponent(state.month);
        const [dashboard, expenses, subscriptions, budget] = await Promise.all([
            api(`/api/analytics/dashboard?month=${month}`),
            api(`/api/expenses?month=${month}`),
            api('/api/subscriptions'),
            api(`/api/budget?month=${month}`)
        ]);
        state.dashboard = dashboard;
        state.expenses = expenses || [];
        state.subscriptions = subscriptions || [];
        state.budget = budget;
        renderAll();
    } catch (error) {
        toast(error.message, 'error');
    }
}

function renderAll() {
    renderKpis(state.dashboard.kpis);
    renderHealth(state.dashboard);
    renderBarChart(state.dashboard.categoryAnalytics);
    renderDonutChart(state.dashboard.expenseBreakdown);
    renderAlerts(state.dashboard);
    renderRenewals(state.dashboard.upcomingRenewals);
    renderExpenses();
    renderSubscriptions();
}

/* ----------------------------------------------------------------------- kpis */

function renderKpis(kpis) {
    const target = state.dashboard.scoreBreakdown.targetSavingsPercent;
    $('kpiIncome').textContent = formatINR(kpis.totalIncome);
    $('kpiIncomeSub').textContent = `Savings target ${target}% · ${formatINR(kpis.totalIncome * target / 100)}`;

    $('kpiExpenses').textContent = formatINR(kpis.totalExpenses);
    $('kpiExpensesSub').textContent = `${kpis.expensePercentOfIncome.toFixed(1)}% of income · incl. ${formatINR(kpis.subscriptionMonthly)} subscriptions`;

    const remaining = $('kpiRemaining');
    remaining.textContent = formatINR(kpis.remainingBudget);
    remaining.classList.toggle('text-rose-600', kpis.remainingBudget < 0);
    remaining.classList.toggle('text-slate-900', kpis.remainingBudget >= 0);
    $('kpiRemainingSub').textContent = kpis.remainingBudget < 0
        ? 'Over budget this month'
        : `${kpis.daysRemainingInMonth} of ${kpis.daysInMonth} days left`;

    $('kpiSafeDaily').textContent = formatINR(kpis.safeDailySpend);
    $('kpiSafeDailySub').textContent = `per day for ${kpis.daysRemainingInMonth} remaining day(s)`;
}

/* ----------------------------------------------------------------------- health */

function renderHealth(dashboard) {
    const style = GRADE_STYLE[dashboard.healthGrade] || GRADE_STYLE.AT_RISK;
    const badge = $('healthGradeBadge');
    badge.textContent = prettyEnum(dashboard.healthGrade);
    badge.className = 'badge ' + style.badge;

    $('healthScoreValue').textContent = dashboard.healthScore;
    $('healthInsight').textContent = dashboard.healthInsight;

    const breakdown = dashboard.scoreBreakdown;
    $('scoreBreakdown').innerHTML = [
        ['Savings', breakdown.savingsDeduction],
        ['Categories', breakdown.categoryDeduction],
        ['Leaks', breakdown.subscriptionDeduction]
    ].map(([label, value]) => `
        <div class="text-center">
            <div class="text-[15px] font-extrabold ${value > 0 ? 'text-rose-500' : 'text-emerald-600'}">
                ${value > 0 ? '−' : ''}${Number(value).toFixed(0)}
            </div>
            <div class="text-[10px] font-semibold uppercase tracking-wide text-slate-400 mt-0.5">${label}</div>
        </div>`).join('');

    if (charts.gauge) charts.gauge.destroy();
    charts.gauge = new Chart($('gaugeChart').getContext('2d'), {
        type: 'doughnut',
        data: {
            datasets: [{
                data: [dashboard.healthScore, Math.max(0, 100 - dashboard.healthScore)],
                backgroundColor: [style.color, '#eef2f7'],
                borderWidth: 0,
                hoverBackgroundColor: [style.color, '#eef2f7']
            }]
        },
        options: {
            responsive: true,
            maintainAspectRatio: false,
            rotation: -90,
            circumference: 180,
            cutout: '76%',
            plugins: { legend: { display: false }, tooltip: { enabled: false } },
            animation: { duration: 700, easing: 'easeOutCubic' }
        }
    });
}

/* ----------------------------------------------------------------------- charts */

function renderBarChart(categoryAnalytics) {
    const labels = categoryAnalytics.map((c) => prettyEnum(c.category));
    const allocated = categoryAnalytics.map((c) => c.allocated);
    const spent = categoryAnalytics.map((c) => c.spent);
    const spentColors = categoryAnalytics.map((c) => (c.spent > c.allocated ? '#f43f5e' : '#10b981'));

    if (charts.bar) charts.bar.destroy();
    charts.bar = new Chart($('barChart').getContext('2d'), {
        type: 'bar',
        data: {
            labels,
            datasets: [
                {
                    label: 'Allocated',
                    data: allocated,
                    backgroundColor: '#a5b4fc',
                    borderRadius: 6,
                    barPercentage: 0.85,
                    categoryPercentage: 0.6
                },
                {
                    label: 'Spent',
                    data: spent,
                    backgroundColor: spentColors,
                    borderRadius: 6,
                    barPercentage: 0.85,
                    categoryPercentage: 0.6
                }
            ]
        },
        options: {
            responsive: true,
            maintainAspectRatio: false,
            plugins: {
                legend: { display: false },
                tooltip: { callbacks: { label: (ctx) => `${ctx.dataset.label}: ${formatINR(ctx.parsed.y)}` } }
            },
            scales: {
                x: { grid: { display: false }, ticks: { font: { size: 11 }, color: '#64748b' } },
                y: {
                    beginAtZero: true,
                    grid: { color: '#f1f5f9' },
                    ticks: { font: { size: 11 }, color: '#94a3b8', callback: (value) => formatAxis(value) }
                }
            }
        }
    });
}

function renderDonutChart(breakdown) {
    if (!breakdown || breakdown.length === 0) {
        if (charts.donut) { charts.donut.destroy(); charts.donut = null; }
        return;
    }
    const labels = breakdown.map((b) => prettyEnum(b.category));
    const data = breakdown.map((b) => b.amount);
    const colors = breakdown.map((b) => CATEGORY_COLORS[b.category] || '#94a3b8');

    if (charts.donut) charts.donut.destroy();
    charts.donut = new Chart($('donutChart').getContext('2d'), {
        type: 'doughnut',
        data: { labels, datasets: [{ data, backgroundColor: colors, borderWidth: 2, borderColor: '#fff' }] },
        options: {
            responsive: true,
            maintainAspectRatio: false,
            cutout: '60%',
            plugins: {
                legend: {
                    position: 'right',
                    labels: { boxWidth: 10, boxHeight: 10, padding: 9, font: { size: 11 }, color: '#475569' }
                },
                tooltip: {
                    callbacks: {
                        label: (ctx) => {
                            const item = breakdown[ctx.dataIndex];
                            return ` ${item.category}: ${formatINR(item.amount)} (${item.percent}%)`;
                        }
                    }
                }
            }
        }
    });
}

/* ----------------------------------------------------------------------- alerts */

function renderAlerts(dashboard) {
    const items = [];

    dashboard.velocityAlerts.forEach((alert) => {
        const critical = alert.severity === 'OVERSPENT';
        items.push({
            tone: critical ? 'alert-rose' : 'alert-amber',
            icon: critical ? '!' : '⚡',
            color: critical ? '#e11d48' : '#f59e0b',
            title: critical ? `${prettyEnum(alert.category)} over budget` : `${prettyEnum(alert.category)} burning fast`,
            body: alert.message
        });
    });

    dashboard.subscriptionLeaks.forEach((leak) => {
        const duplicate = leak.type === 'DUPLICATE_CATEGORY';
        items.push({
            tone: duplicate ? 'alert-amber' : 'alert-rose',
            icon: '₹',
            color: duplicate ? '#f59e0b' : '#e11d48',
            title: duplicate ? `Duplicate ${prettyEnum(leak.category)} subscriptions` : 'High subscription load',
            body: leak.message
        });
    });

    const countBadge = $('alertsCount');
    countBadge.textContent = items.length;
    countBadge.className = 'badge ' + (items.length === 0 ? 'badge-emerald' : items.length > 2 ? 'badge-rose' : 'badge-amber');

    if (items.length === 0) {
        $('alertsContainer').innerHTML = `
            <div class="alert-card alert-slate">
                <div class="alert-icon" style="background:#10b981">✓</div>
                <div>
                    <div class="alert-title">All clear</div>
                    <div class="alert-body">No spending velocity warnings or subscription leaks detected this month.</div>
                </div>
            </div>`;
        return;
    }

    $('alertsContainer').innerHTML = items.map((item) => `
        <div class="alert-card ${item.tone}">
            <div class="alert-icon" style="background:${item.color}">${item.icon}</div>
            <div>
                <div class="alert-title">${escapeHtml(item.title)}</div>
                <div class="alert-body">${escapeHtml(item.body)}</div>
            </div>
        </div>`).join('');
}

function renderRenewals(renewals) {
    if (!renewals || renewals.length === 0) {
        $('renewalsList').innerHTML = `
            <div class="text-center text-sm text-slate-400 py-8">No renewals in the next 7 days.</div>`;
        return;
    }
    $('renewalsList').innerHTML = renewals.map((renewal) => `
        <div class="renewal-row">
            <div class="renewal-day">
                <div class="text-lg font-extrabold text-slate-900 leading-none">${renewal.daysUntil}</div>
                <div class="text-[9px] font-bold uppercase text-slate-400 mt-0.5">days</div>
            </div>
            <div class="flex-1 min-w-0">
                <div class="text-[13px] font-bold text-slate-800 truncate">${escapeHtml(renewal.name)}</div>
                <div class="text-[11px] text-slate-400">${shortDate(renewal.nextRenewalDate)} · ${prettyEnum(renewal.billingCycle)}</div>
            </div>
            <span class="badge badge-xs badge-rose">Due Soon</span>
            <div class="text-[13px] font-extrabold text-slate-700 w-16 text-right">${formatINR(renewal.amount)}</div>
        </div>`).join('');
}

/* ----------------------------------------------------------------------- expenses */

function renderExpenses() {
    const body = $('expensesTableBody');
    const empty = $('expensesEmpty');
    const filtered = state.expenseFilter === 'ALL'
        ? state.expenses
        : state.expenses.filter((expense) => expense.category === state.expenseFilter);

    const total = state.expenses.reduce((sum, expense) => sum + expense.amount, 0);
    $('expensesSummary').textContent = `${state.expenses.length} expense(s) · ${formatINR(total)} this month`;

    if (filtered.length === 0) {
        body.innerHTML = '';
        empty.classList.remove('hidden');
        empty.textContent = state.expenses.length === 0
            ? 'No expenses for this month yet.'
            : 'No expenses match the selected category.';
        return;
    }
    empty.classList.add('hidden');

    body.innerHTML = filtered.map((expense) => `
        <tr class="expense-row border-b border-slate-50 transition-colors">
            <td class="px-2 py-2.5 text-[12px] text-slate-500 whitespace-nowrap">${shortDate(expense.expenseDate)}</td>
            <td class="px-2 py-2.5">
                <div class="font-semibold text-slate-800 text-[13px]">${escapeHtml(expense.title)}</div>
                ${expense.notes ? `<div class="text-[11px] text-slate-400 truncate max-w-[180px]">${escapeHtml(expense.notes)}</div>` : ''}
            </td>
            <td class="px-2 py-2.5">
                <span class="badge badge-xs" style="background:${CATEGORY_COLORS[expense.category]}1a;color:${CATEGORY_COLORS[expense.category]}">
                    ${prettyEnum(expense.category)}
                </span>
            </td>
            <td class="px-2 py-2.5 text-right font-bold text-slate-900 text-[13px] whitespace-nowrap">${formatINR(expense.amount)}</td>
            <td class="px-2 py-2.5 text-right">
                <button class="delete-btn text-slate-300 hover:text-rose-500 transition-colors" data-expense="${expense.id}" title="Delete">
                    <svg class="w-4 h-4" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"
                         stroke-linecap="round" stroke-linejoin="round">
                        <path d="M3 6h18M8 6V4h8v2M19 6l-1 14H6L5 6M10 11v6M14 11v6"/>
                    </svg>
                </button>
            </td>
        </tr>`).join('');

    body.querySelectorAll('[data-expense]').forEach((button) => {
        button.addEventListener('click', () => deleteExpense(Number(button.dataset.expense)));
    });
}

async function deleteExpense(id) {
    try {
        await api(`/api/expenses/${id}`, { method: 'DELETE' });
        toast('Expense deleted');
        await refresh();
    } catch (error) {
        toast(error.message, 'error');
    }
}

/* ----------------------------------------------------------------------- subscriptions */

function renderSubscriptions() {
    const container = $('subscriptionsList');
    const empty = $('subscriptionsEmpty');
    const active = state.subscriptions.filter((s) => s.active);
    const monthly = active.reduce((sum, s) => sum + s.monthlyCost, 0);
    $('subscriptionsSummary').textContent =
        `${active.length} active / ${state.subscriptions.length} total · ${formatINR(monthly)}/month`;

    if (state.subscriptions.length === 0) {
        container.innerHTML = '';
        empty.classList.remove('hidden');
        return;
    }
    empty.classList.add('hidden');

    container.innerHTML = state.subscriptions.map((subscription) => `
        <div class="subscription-row flex items-center gap-3 p-3 rounded-xl border border-slate-100 transition-colors ${subscription.active ? '' : 'opacity-60'}">
            <div class="w-9 h-9 rounded-lg flex items-center justify-center text-white font-bold text-[13px] shrink-0"
                 style="background:${CATEGORY_COLORS[subscription.category === 'CLOUD' ? 'UTILITIES' : subscription.category] || '#6366f1'}">
                ${escapeHtml(subscription.name.charAt(0).toUpperCase())}
            </div>
            <div class="flex-1 min-w-0">
                <div class="flex items-center gap-2">
                    <span class="font-bold text-slate-800 text-[13.5px] truncate">${escapeHtml(subscription.name)}</span>
                    ${subscription.dueSoon ? '<span class="badge badge-xs badge-rose">Due Soon</span>' : ''}
                    ${subscription.active ? '' : '<span class="badge badge-xs badge-slate">Paused</span>'}
                </div>
                <div class="text-[11px] text-slate-400 mt-0.5">
                    ${prettyEnum(subscription.category)} · ${prettyEnum(subscription.billingCycle)}
                    ${subscription.nextRenewalDate ? `· renews ${shortDate(subscription.nextRenewalDate)}` : ''}
                    ${subscription.daysUntilRenewal >= 0 ? `(${subscription.daysUntilRenewal}d)` : ''}
                </div>
            </div>
            <div class="text-right shrink-0">
                <div class="font-extrabold text-slate-900 text-[13.5px]">${formatINR(subscription.amount)}</div>
                <div class="text-[10px] text-slate-400">${formatINR(subscription.monthlyCost)}/mo</div>
            </div>
            <input type="checkbox" class="switch-input" ${subscription.active ? 'checked' : ''}
                   data-toggle="${subscription.id}" title="Pause / resume"/>
            <button class="text-slate-300 hover:text-rose-500 transition-colors" data-subscription="${subscription.id}" title="Delete">
                <svg class="w-4 h-4" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"
                     stroke-linecap="round" stroke-linejoin="round">
                    <path d="M3 6h18M8 6V4h8v2M19 6l-1 14H6L5 6M10 11v6M14 11v6"/>
                </svg>
            </button>
        </div>`).join('');

    container.querySelectorAll('[data-toggle]').forEach((input) => {
        input.addEventListener('change', () => toggleSubscription(Number(input.dataset.toggle)));
    });
    container.querySelectorAll('[data-subscription]').forEach((button) => {
        button.addEventListener('click', () => deleteSubscription(Number(button.dataset.subscription)));
    });
}

async function toggleSubscription(id) {
    try {
        await api(`/api/subscriptions/${id}/toggle`, { method: 'PATCH' });
        await refresh();
    } catch (error) {
        toast(error.message, 'error');
    }
}

async function deleteSubscription(id) {
    try {
        await api(`/api/subscriptions/${id}`, { method: 'DELETE' });
        toast('Subscription deleted');
        await refresh();
    } catch (error) {
        toast(error.message, 'error');
    }
}

/* ----------------------------------------------------------------------- modals */

function openModal(id) {
    $(id).classList.remove('hidden');
}

function closeModal(id) {
    $(id).classList.add('hidden');
}

function openExpenseModal() {
    const form = $('expenseForm');
    form.reset();
    form.querySelector('[name="expenseDate"]').value = toDateString(new Date());
    form.querySelector('[name="category"]').value = 'FOOD';
    openModal('expenseModal');
}

function openSubscriptionModal() {
    const form = $('subscriptionForm');
    form.reset();
    const today = new Date();
    form.querySelector('[name="nextRenewalDate"]').value = toDateString(new Date(today.getTime() + 30 * 86400000));
    form.querySelector('[name="active"]').checked = true;
    openModal('subscriptionModal');
}

function openBudgetModal() {
    const budget = state.budget || { monthlyIncome: 0, savingsTargetPercent: 20, categoryLimits: [] };
    const form = $('budgetForm');
    form.querySelector('[name="monthYear"]').value = state.month;
    form.querySelector('[name="monthlyIncome"]').value = budget.monthlyIncome;
    form.querySelector('[name="savingsTargetPercent"]').value = budget.savingsTargetPercent;

    const existing = new Map((budget.categoryLimits || []).map((limit) => [limit.category, limit.allocatedAmount]));
    $('budgetLimitsGrid').innerHTML = EXPENSE_CATEGORIES.map((category) => `
        <label class="field">
            <span class="field-label">${prettyEnum(category)}</span>
            <input type="number" min="0" step="100" class="input" data-limit="${category}"
                   value="${existing.has(category) ? existing.get(category) : 0}"/>
        </label>`).join('');

    updateAllocatedHint();
    $('budgetLimitsGrid').querySelectorAll('[data-limit]').forEach((input) => {
        input.addEventListener('input', updateAllocatedHint);
    });
    openModal('budgetModal');
}

function updateAllocatedHint() {
    let total = 0;
    $('budgetLimitsGrid').querySelectorAll('[data-limit]').forEach((input) => {
        total += Number(input.value || 0);
    });
    const income = Number($('budgetForm').querySelector('[name="monthlyIncome"]').value || 0);
    const percent = income > 0 ? (total / income * 100).toFixed(0) : '0';
    $('budgetAllocatedHint').textContent = `${formatINR(total)} allocated (${percent}% of income)`;
}

function closeOnSuccess(id, message) {
    closeModal(id);
    toast(message);
    refresh();
}

async function submitExpense(event) {
    event.preventDefault();
    const form = event.target;
    const payload = {
        title: form.querySelector('[name="title"]').value.trim(),
        amount: Number(form.querySelector('[name="amount"]').value),
        category: form.querySelector('[name="category"]').value,
        expenseDate: form.querySelector('[name="expenseDate"]').value,
        notes: form.querySelector('[name="notes"]').value.trim() || null
    };
    try {
        await api('/api/expenses', { method: 'POST', body: JSON.stringify(payload) });
        closeOnSuccess('expenseModal', 'Expense added');
    } catch (error) {
        toast(error.message, 'error');
    }
}

async function submitSubscription(event) {
    event.preventDefault();
    const form = event.target;
    const payload = {
        name: form.querySelector('[name="name"]').value.trim(),
        category: form.querySelector('[name="category"]').value,
        amount: Number(form.querySelector('[name="amount"]').value),
        billingCycle: form.querySelector('[name="billingCycle"]').value,
        nextRenewalDate: form.querySelector('[name="nextRenewalDate"]').value,
        active: form.querySelector('[name="active"]').checked
    };
    try {
        await api('/api/subscriptions', { method: 'POST', body: JSON.stringify(payload) });
        closeOnSuccess('subscriptionModal', 'Subscription added');
    } catch (error) {
        toast(error.message, 'error');
    }
}

async function submitBudget(event) {
    event.preventDefault();
    const form = event.target;
    const categoryLimits = [];
    $('budgetLimitsGrid').querySelectorAll('[data-limit]').forEach((input) => {
        categoryLimits.push({ category: input.dataset.limit, allocatedAmount: Number(input.value || 0) });
    });
    const payload = {
        monthYear: form.querySelector('[name="monthYear"]').value,
        monthlyIncome: Number(form.querySelector('[name="monthlyIncome"]').value),
        savingsTargetPercent: Number(form.querySelector('[name="savingsTargetPercent"]').value),
        categoryLimits
    };
    try {
        await api('/api/budget', { method: 'PUT', body: JSON.stringify(payload) });
        closeOnSuccess('budgetModal', 'Budget updated');
    } catch (error) {
        toast(error.message, 'error');
    }
}
