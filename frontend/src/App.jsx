
import { useEffect, useState } from 'react'

async function api(path, body) {
  const res = await fetch('/api' + path, body === undefined ? {} : {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(body),
  })

  const data = await res.json()
  if (!res.ok) throw new Error(data.message || 'Request failed. Please try again.')
  return data
}

const rupees = n => '₹' + Number(n).toLocaleString('en-IN', {
  minimumFractionDigits: 2,
  maximumFractionDigits: 2,
})

const Avatar = ({ name }) => (
  <span className="avatar" aria-hidden="true">
    {(name || '?')[0].toUpperCase()}
  </span>
)

const DEMOS = [
  {
    icon: '🏝️',
    name: 'Goa Girls Trip',
    note: 'Equal split',
    people: ['Asha', 'Riya', 'Meera'],
    bills: [
      ['Beach stay', 7200, 0, 'EQUAL', []],
      ['Seafood dinner', 2100, 1, 'EQUAL', []],
      ['Scooter rent', 900, 2, 'EQUAL', []],
    ],
  },
  {
    icon: '🏡',
    name: 'Flat 302',
    note: 'Percentage split',
    people: ['Neha', 'Isha', 'Pooja'],
    bills: [
      ['Rent', 18000, 0, 'PERCENTAGE', [40, 30, 30]],
      ['Wi-Fi', 999, 1, 'EQUAL', []],
      ['Groceries', 2400, 2, 'EQUAL', []],
    ],
  },
  {
    icon: '🎂',
    name: 'Birthday Party',
    note: 'Exact amounts',
    people: ['Sana', 'Kavya', 'Tara', 'Divya'],
    bills: [
      ['Cake', 1600, 0, 'EQUAL', []],
      ['Gift', 3000, 1, 'EXACT', [1000, 500, 750, 750]],
      ['Decorations', 1200, 2, 'EQUAL', []],
    ],
  },
]

async function createDemo(demo) {
  let g = await api('/groups', { name: demo.name })
  const base = `/groups/${g.id}`

  for (const name of demo.people) {
    g = await api(base + '/members', {
      name,
      email: `${name}.${Date.now()}@example.com`,
    })
  }

  const ids = demo.people.map(
    n => g.members.find(m => m.name === n).id
  )

  for (const [description, amount, payer, splitType, values] of demo.bills) {
    g = await api(base + '/expenses', {
      description,
      amount,
      paidBy: ids[payer],
      participants: ids,
      splitType,
      values,
    })
  }

  return g
}

export default function App() {
  const [groups, setGroups] = useState([])
  const [activeId, setActiveId] = useState('')
  const [error, setError] = useState('')
  const [success, setSuccess] = useState('')
  const [busy, setBusy] = useState(false)
  const [loading, setLoading] = useState(true)
  const [name, setName] = useState('')

  useEffect(() => {
    api('/groups')
      .then(setGroups)
      .catch(e => setError(e.message))
      .finally(() => setLoading(false))
  }, [])

  const group = groups.find(g => g.id === activeId) || groups[0]

  async function run(request, message = '') {
    setBusy(true)
    setError('')
    setSuccess('')

    try {
      const updated = await request()

      setGroups(old =>
        old.some(g => g.id === updated.id)
          ? old.map(g => g.id === updated.id ? updated : g)
          : [...old, updated]
      )

      setActiveId(updated.id)
      if (message) setSuccess(message)
      return true
    } catch (e) {
      setError(e.message)
      return false
    } finally {
      setBusy(false)
    }
  }

  const send = (path, body, message = '') =>
    run(() => api(path, body), message)

  async function createGroup(e) {
    e.preventDefault()
    if (!name.trim()) return

    if (await send('/groups', { name: name.trim() }, 'Your group has been created.')) {
      setName('')
    }
  }

  return (
    <main className="app-shell">
      <header className="topbar">
        <a className="brand" href="/" aria-label="Hisaab home">
          <span className="brand-mark">H</span>
          <span>hisaab<span className="brand-dot">.</span></span>
        </a>

        <div className="topbar-right">
          <span className="demo-label">
            <span className="status-dot" />
            Demo workspace
          </span>
          <div className="profile-avatar">H</div>
        </div>
      </header>

      <section className="welcome">
        <div>
          <p className="eyebrow">YOUR EXPENSE DASHBOARD</p>
          <h1>Good to see you<span className="heading-dot">.</span></h1>
          <p className="welcome-text">
            Keep track of shared expenses and settle up with friends.
          </p>
        </div>
        <div className="welcome-icon">✳</div>
      </section>

      {(error || success) && (
        <div className={error ? 'notice error' : 'notice success'} role="alert">
          <span>{error ? '!' : '✓'}</span>
          {error || success}
          <button
            className="notice-close"
            onClick={() => { setError(''); setSuccess('') }}
            aria-label="Dismiss message"
          >
            ×
          </button>
        </div>
      )}

      <section className="group-toolbar">
        <div className="section-heading">
          <div>
            <p className="eyebrow">WORKSPACE</p>
            <h2>Your groups</h2>
          </div>
        </div>

        <div className="group-actions">
          <form className="create-group-form" onSubmit={createGroup}>
            <input
              placeholder="Enter group name"
              aria-label="New group name"
              required
              value={name}
              onChange={e => setName(e.target.value)}
            />
            <button className="primary-btn" disabled={busy}>
              <span>＋</span> New group
            </button>
          </form>
        </div>
      </section>

      <nav className="group-tabs" aria-label="Expense groups">
        {groups.map(g => (
          <button
            key={g.id}
            className={g.id === group?.id ? 'group-tab active' : 'group-tab'}
            onClick={() => setActiveId(g.id)}
          >
            <span className="group-tab-icon">◈</span>
            {g.name}
          </button>
        ))}
      </nav>

      {loading ? (
        <div className="empty-state">
          <div className="loader" />
          <p>Loading your workspace...</p>
        </div>
      ) : (
        <>
          {!group && (
            <section className="empty-state">
              <div className="empty-icon">◈</div>
              <h2>Your expense space starts here</h2>
              <p>Create a group or explore a demo to get started.</p>
            </section>
          )}

          <section className="demo-section">
            <div className="section-heading">
              <div>
                <p className="eyebrow">GET STARTED</p>
                <h2>Explore a sample group</h2>
              </div>
              <span className="subtle-text">Try different split types</span>
            </div>

            <div className="demo-grid">
              {DEMOS.map(d => {
                const made = groups.find(g => g.name === d.name)

                return (
                  <button
                    key={d.name}
                    className="demo-card"
                    disabled={busy}
                    onClick={() => made
                      ? setActiveId(made.id)
                      : run(() => createDemo(d), 'Sample group created successfully.')
                    }
                  >
                    <span className="demo-icon">{d.icon}</span>
                    <span className="demo-info">
                      <b>{d.name}</b>
                      <small>{d.people.length} members · {d.note}</small>
                    </span>
                    <span className="demo-arrow">{made ? '↗' : '+'}</span>
                  </button>
                )
              })}
            </div>
          </section>

          {group && (
            <GroupScreen
              key={group.id}
              group={group}
              send={send}
              busy={busy}
              setSuccess={setSuccess}
              setError={setError}
            />
          )}
        </>
      )}

      <footer className="footer">
        <span className="footer-brand">hisaab.</span>
        <span>Split fairly. Stay friends.</span>
      </footer>
    </main>
  )
}

function GroupScreen({ group, send, busy, setSuccess, setError }) {
  const base = `/groups/${group.id}`
  const { members, expenses, debts } = group

  const nameOf = id =>
    members.find(m => m.id === id)?.name || 'Unknown'

  const [person, setPerson] = useState({ name: '', email: '' })
  const [copied, setCopied] = useState(false)

  const total = expenses.reduce((sum, x) => sum + Number(x.amount), 0)

  const net = id =>
    debts.reduce(
      (s, d) =>
        s + (d.to === id ? Number(d.amount) : 0)
          - (d.from === id ? Number(d.amount) : 0),
      0
    )

  const biggest = Math.max(1, ...members.map(m => Math.abs(net(m.id))))
  const owed = debts.reduce((sum, d) => sum + Number(d.amount), 0)

  async function addMember(e) {
    e.preventDefault()

    const ok = await send(
      base + '/members',
      { name: person.name.trim(), email: person.email.trim() },
      'Member added successfully.'
    )

    if (ok) setPerson({ name: '', email: '' })
  }

  async function copySummary() {
    try {
      const lines = debts.map(
        d => `${nameOf(d.from)} pays ${nameOf(d.to)} ${rupees(d.amount)}`
      )

      await navigator.clipboard.writeText(
        [group.name, ...lines].join('\n')
      )

      setCopied(true)
      setSuccess('Settlement summary copied.')
      setError('')
      setTimeout(() => setCopied(false), 2500)
    } catch {
      setError('Unable to copy. Please check clipboard permissions.')
    }
  }

  return (
    <>
      <section className="stats-grid">
        <div className="stat-card stat-primary">
          <div className="stat-top">
            <span className="stat-icon">₹</span>
            <span className="stat-caption">GROUP OVERVIEW</span>
          </div>
          <p>Total expenses</p>
          <h3>{rupees(total)}</h3>
          <small>Across {expenses.length} transactions</small>
        </div>

        <div className="stat-card">
          <div className="stat-top">
            <span className="stat-icon soft-blue">♙</span>
            <span className="stat-caption">PEOPLE</span>
          </div>
          <p>Total members</p>
          <h3>{members.length}</h3>
          <small>Sharing this group</small>
        </div>

        <div className="stat-card">
          <div className="stat-top">
            <span className="stat-icon soft-green">↗</span>
            <span className="stat-caption">SETTLEMENTS</span>
          </div>
          <p>Outstanding balance</p>
          <h3>{rupees(owed)}</h3>
          <small>{debts.length} pending payments</small>
        </div>
      </section>

      <div className="dashboard-grid">
        <section className="panel balance-panel">
          <div className="panel-header">
            <div>
              <p className="eyebrow">GROUP SUMMARY</p>
              <h2>Member balances</h2>
            </div>
            <span className="panel-icon">◎</span>
          </div>

          {members.length === 0 ? (
            <p className="empty-copy">Add members to see balances.</p>
          ) : (
            <div className="balance-list">
              {members.map(m => {
                const n = net(m.id)
                const positive = n >= 0

                return (
                  <div className="balance-item" key={m.id}>
                    <div className="balance-person">
                      <Avatar name={m.name} />
                      <div>
                        <b>{m.name}</b>
                        <small>{positive ? 'Gets back' : 'Owes'}</small>
                      </div>
                    </div>

                    <div className="balance-value">
                      <b className={positive ? 'positive' : 'negative'}>
                        {positive ? '+' : '−'}{rupees(Math.abs(n))}
                      </b>
                      <div className="balance-track">
                        <span
                          className={positive ? 'balance-fill positive-fill' : 'balance-fill negative-fill'}
                          style={{ width: `${Math.abs(n) / biggest * 100}%` }}
                        />
                      </div>
                    </div>
                  </div>
                )
              })}
            </div>
          )}

          <div className="panel-divider" />

          <div className="panel-subheading">
            <div>
              <p className="eyebrow">GROUP PEOPLE</p>
              <h3>Add a member</h3>
            </div>
          </div>

          <form className="member-form" onSubmit={addMember}>
            <input
              placeholder="Full name"
              aria-label="Member name"
              required
              value={person.name}
              onChange={e => setPerson({ ...person, name: e.target.value })}
            />
            <input
              type="email"
              placeholder="Email address"
              aria-label="Member email"
              required
              value={person.email}
              onChange={e => setPerson({ ...person, email: e.target.value })}
            />
            <button className="secondary-btn" disabled={busy}>
              ＋ Add member
            </button>
          </form>
        </section>

        <section className="panel settlement-panel">
          <div className="panel-header">
            <div>
              <p className="eyebrow">PAYMENT OVERVIEW</p>
              <h2>Settle up</h2>
            </div>
            <span className="panel-icon green-icon">↗</span>
          </div>

          {debts.length === 0 ? (
            <div className="settled-state">
              <span className="settled-icon">✓</span>
              <h3>All settled up!</h3>
              <p>Everyone is square. Friendship intact.</p>
            </div>
          ) : (
            <>
              <p className="panel-description">
                Here is who needs to pay whom.
              </p>

              <div className="settlement-list">
                {debts.map(d => (
                  <div className="settlement-item" key={d.from + d.to}>
                    <div className="settlement-people">
                      <div className="settlement-flow">
                        <Avatar name={nameOf(d.from)} />
                        <span>→</span>
                        <Avatar name={nameOf(d.to)} />
                      </div>
                      <div>
                        <b>{nameOf(d.from)} <span>pays</span> {nameOf(d.to)}</b>
                        <small>Pending payment</small>
                      </div>
                    </div>

                    <div className="settlement-action">
                      <b>{rupees(d.amount)}</b>
                      <button
                        className="paid-btn"
                        disabled={busy}
                        onClick={() => send(
                          base + '/settlements',
                          d,
                          'Payment marked as settled.'
                        )}
                      >
                        Mark paid
                      </button>
                    </div>
                  </div>
                ))}
              </div>

              <div className="settlement-footer">
                {debts.length > 1 && (
                  <button
                    className="text-btn"
                    disabled={busy}
                    onClick={() => send(
                      base + '/simplify',
                      {},
                      'Debts simplified successfully.'
                    )}
                  >
                    Simplify debts
                  </button>
                )}

                <button className="text-btn" onClick={copySummary}>
                  {copied ? '✓ Copied' : 'Copy summary ↗'}
                </button>
              </div>
            </>
          )}
        </section>

        {members.length > 0 && (
          <ExpenseForm
            members={members}
            busy={busy}
            onSave={v => send(
              base + '/expenses',
              v,
              'Expense added successfully.'
            )}
          />
        )}

        <section className="panel expenses-panel">
          <div className="panel-header">
            <div>
              <p className="eyebrow">TRANSACTION HISTORY</p>
              <h2>Recent expenses</h2>
            </div>
            <span className="panel-icon">▤</span>
          </div>

          {expenses.length === 0 ? (
            <div className="empty-copy">
              No expenses yet. Add your first transaction.
            </div>
          ) : (
            <div className="expense-list">
              {[...expenses].reverse().map((x, i) => (
                <div className="expense-item" key={x.id}>
                  <div className={`expense-icon expense-icon-${i % 4}`}>
                    {['↗', '▤', '◇', '＋'][i % 4]}
                  </div>
                  <div className="expense-info">
                    <b>{x.description}</b>
                    <small>Paid by {nameOf(x.paidBy)}</small>
                  </div>
                  <b className="expense-amount">{rupees(x.amount)}</b>
                </div>
              ))}
            </div>
          )}
        </section>
      </div>
    </>
  )
}

function ExpenseForm({ members, onSave, busy }) {
  const empty = {
    description: '',
    amount: '',
    paidBy: members[0]?.id || '',
    splitType: 'EQUAL',
  }

  const [form, setForm] = useState(empty)
  const [shares, setShares] = useState({})
  const [skipped, setSkipped] = useState([])
  const [validation, setValidation] = useState('')

  const set = e => {
    const { name, value } = e.target
    setForm(old => ({ ...old, [name]: value }))
    setValidation('')
  }

  const people = members.filter(m => !skipped.includes(m.id))

  const target = form.splitType === 'PERCENTAGE'
    ? 100
    : Number(form.amount || 0)

  const assigned = people.reduce(
    (s, m) => s + Number(shares[m.id] || 0),
    0
  )

  const left = target - assigned
  const validTotal = Math.abs(left) < 0.011

  async function submit(e) {
    e.preventDefault()
    setValidation('')

    if (people.length === 0) {
      setValidation('Select at least one participant.')
      return
    }

    if (!form.amount || Number(form.amount) <= 0) {
      setValidation('Enter a valid expense amount.')
      return
    }

    if (form.splitType !== 'EQUAL' && !validTotal) {
      setValidation(
        form.splitType === 'PERCENTAGE'
          ? 'Percentages must add up to 100%.'
          : 'Assigned amounts must equal the total expense.'
      )
      return
    }

    const ok = await onSave({
      ...form,
      amount: Number(form.amount),
      paidBy: form.paidBy || members[0].id,
      participants: people.map(m => m.id),
      values: form.splitType === 'EQUAL'
        ? []
        : people.map(m => Number(shares[m.id] || 0)),
    })

    if (ok) {
      setForm({ ...empty, paidBy: members[0]?.id || '' })
      setShares({})
      setSkipped([])
      setValidation('')
    }
  }

  function togglePerson(id) {
    setSkipped(old =>
      old.includes(id)
        ? old.filter(i => i !== id)
        : [...old, id]
    )
  }

  return (
    <section className="panel add-expense-panel">
      <div className="panel-header">
        <div>
          <p className="eyebrow">NEW TRANSACTION</p>
          <h2>Add an expense</h2>
        </div>
        <span className="panel-icon expense-plus">＋</span>
      </div>

      <form className="expense-form" onSubmit={submit}>
        <div className="form-field">
          <label htmlFor="expense-description">Expense name</label>
          <input
            id="expense-description"
            name="description"
            placeholder="e.g. Dinner, groceries, rent"
            required
            value={form.description}
            onChange={set}
          />
        </div>

        <div className="form-field">
          <label htmlFor="expense-amount">Total amount (₹)</label>
          <div className="amount-input">
            <span>₹</span>
            <input
              id="expense-amount"
              name="amount"
              type="number"
              step="0.01"
              min="0.01"
              placeholder="0.00"
              required
              value={form.amount}
              onChange={set}
            />
          </div>
        </div>

        <div className="form-row">
          <div className="form-field">
            <label htmlFor="expense-payer">Paid by</label>
            <select
              id="expense-payer"
              name="paidBy"
              value={form.paidBy}
              onChange={set}
            >
              {members.map(m => (
                <option key={m.id} value={m.id}>{m.name}</option>
              ))}
            </select>
          </div>

          <div className="form-field">
            <label htmlFor="expense-split">Split method</label>
            <select
              id="expense-split"
              name="splitType"
              value={form.splitType}
              onChange={e => {
                set(e)
                setShares({})
              }}
            >
              <option value="EQUAL">Equally</option>
              <option value="EXACT">Exact amounts</option>
              <option value="PERCENTAGE">Percentages</option>
            </select>
          </div>
        </div>

        <div className="participant-section">
          <div className="participant-heading">
            <div>
              <label>Split between</label>
              <small>Select who participated in this expense.</small>
            </div>
            <span>{people.length} of {members.length} selected</span>
          </div>

          <div className="participant-list">
            {members.map(m => {
              const selected = !skipped.includes(m.id)

              return (
                <div
                  className={selected ? 'participant-item selected' : 'participant-item'}
                  key={m.id}
                >
                  <label className="participant-check">
                    <input
                      type="checkbox"
                      checked={selected}
                      onChange={() => togglePerson(m.id)}
                    />
                    <Avatar name={m.name} />
                    <span>{m.name}</span>
                  </label>

                  {form.splitType !== 'EQUAL' && selected && (
                    <div className="share-input">
                      <input
                        type="number"
                        step="0.01"
                        min="0"
                        aria-label={`Share for ${m.name}`}
                        placeholder="0"
                        value={shares[m.id] ?? ''}
                        onChange={e => setShares({
                          ...shares,
                          [m.id]: e.target.value,
                        })}
                      />
                      <span>{form.splitType === 'PERCENTAGE' ? '%' : '₹'}</span>
                    </div>
                  )}
                </div>
              )
            })}
          </div>
        </div>

        {form.splitType !== 'EQUAL' && (
          <div className={validTotal ? 'split-summary valid' : 'split-summary'}>
            <span>
              {form.splitType === 'PERCENTAGE'
                ? 'Percentage assigned'
                : 'Amount assigned'}
            </span>
            <b>
              {assigned.toFixed(2)}
              {form.splitType === 'PERCENTAGE' ? '%' : ' ₹'}
            </b>
            <small>
              {validTotal
                ? '✓ Split amount matches'
                : `Remaining: ${left.toFixed(2)}${form.splitType === 'PERCENTAGE' ? '%' : ' ₹'}`}
            </small>
          </div>
        )}

        {validation && (
          <p className="form-error" role="alert">{validation}</p>
        )}

        <button className="primary-btn submit-expense" disabled={busy}>
          {busy ? 'Saving...' : '＋ Add expense'}
        </button>
      </form>
    </section>
  )
}
