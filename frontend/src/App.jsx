import { useEffect, useState } from 'react'

async function api(path, body) {
  const res = await fetch('/api' + path, body === undefined ? {} : {
    method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(body),
  })
  const data = await res.json()
  if (!res.ok) throw new Error(data.message || 'Request failed. Check your input.')
  return data
}

const rupees = n => '₹' + n.toLocaleString('en-IN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
const Avatar = ({ name }) => <span className="avatar" aria-hidden="true">{name[0].toUpperCase()}</span>

// Sample groups, created through the real REST API. Each shows a different split type.
const DEMOS = [
  { icon: '🌴', name: 'Goa Girls Trip', note: 'Equal split', people: ['Asha', 'Riya', 'Meera'],
    bills: [['Beach stay', 7200, 0, 'EQUAL', []], ['Seafood dinner', 2100, 1, 'EQUAL', []], ['Scooter rent', 900, 2, 'EQUAL', []]] },
  { icon: '🏡', name: 'Flat 302', note: 'Percentage split', people: ['Neha', 'Isha', 'Pooja'],
    bills: [['Rent', 18000, 0, 'PERCENTAGE', [40, 30, 30]], ['Wi-Fi', 999, 1, 'EQUAL', []], ['Groceries', 2400, 2, 'EQUAL', []]] },
  { icon: '🎂', name: 'Birthday Party', note: 'Exact amounts', people: ['Sana', 'Kavya', 'Tara', 'Divya'],
    bills: [['Cake', 1600, 0, 'EQUAL', []], ['Gift', 3000, 1, 'EXACT', [1000, 500, 750, 750]], ['Decorations', 1200, 2, 'EQUAL', []]] },
]

async function createDemo(demo) {
  let g = await api('/groups', { name: demo.name })
  const base = `/groups/${g.id}`
  for (const name of demo.people)
    g = await api(base + '/members', { name, email: `${name}.${Date.now()}@example.com` })
  const ids = demo.people.map(n => g.members.find(m => m.name === n).id)
  for (const [description, amount, payer, splitType, values] of demo.bills)
    g = await api(base + '/expenses', { description, amount, paidBy: ids[payer], participants: ids, splitType, values })
  return g
}

export default function App() {
  const [groups, setGroups] = useState([])
  const [activeId, setActiveId] = useState('')
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)
  const [name, setName] = useState('')

  useEffect(() => { api('/groups').then(setGroups).catch(e => setError(e.message)) }, [])
  const group = groups.find(g => g.id === activeId) || groups[0]

  // Runs any change, blocks double clicks and shows errors in one place.
  async function run(request) {
    setBusy(true)
    try {
      const updated = await request()
      setGroups(old => old.some(g => g.id === updated.id)
        ? old.map(g => (g.id === updated.id ? updated : g)) : [...old, updated])
      setActiveId(updated.id)
      setError('')
      return true
    } catch (e) {
      setError(e.message)
      return false
    } finally {
      setBusy(false)
    }
  }
  const send = (path, body) => run(() => api(path, body))

  async function createGroup(e) {
    e.preventDefault()
    if (await send('/groups', { name })) setName('')
  }

  return (
    <main>
      <header>
        <h1>🌸 Hisaab</h1>
        <p>Share the fun, split the bill, stay friends. Demo only, so use made-up details.</p>
      </header>
      {error && <p className="error" role="alert">{error}</p>}

      <nav>
        {groups.map(g => (
          <button key={g.id} className={g === group ? 'tab on' : 'tab'} onClick={() => setActiveId(g.id)}>{g.name}</button>
        ))}
        <form onSubmit={createGroup}>
          <input placeholder="New group name" required value={name} onChange={e => setName(e.target.value)} />
          <button disabled={busy}>Create group</button>
        </form>
      </nav>

      <h2>✨ Try a demo</h2>
      <div className="demos">
        {DEMOS.map(d => {
          const made = groups.find(g => g.name === d.name) // reuse, never duplicate
          return (
            <button key={d.name} className="demo" disabled={busy}
              onClick={() => made ? setActiveId(made.id) : run(() => createDemo(d))}>
              <span>{d.icon}</span><b>{d.name}</b><small>{d.people.length} friends · {d.note}</small>
            </button>
          )
        })}
      </div>

      {group && <GroupScreen key={group.id} group={group} send={send} busy={busy} />}
    </main>
  )
}

function GroupScreen({ group, send, busy }) {
  const base = `/groups/${group.id}`
  const { members, expenses, debts } = group
  const nameOf = id => members.find(m => m.id === id)?.name || '?'
  const [person, setPerson] = useState({ name: '', email: '' })
  const [copied, setCopied] = useState(false)

  const total = expenses.reduce((sum, x) => sum + x.amount, 0)
  // Net balance: money coming to you minus money you owe.
  const net = id => debts.reduce((s, d) => s + (d.to === id ? d.amount : 0) - (d.from === id ? d.amount : 0), 0)
  const biggest = Math.max(1, ...members.map(m => Math.abs(net(m.id))))

  async function addMember(e) {
    e.preventDefault()
    if (await send(base + '/members', person)) setPerson({ name: '', email: '' })
  }

  async function copySummary() {
    const lines = debts.map(d => `${nameOf(d.from)} pays ${nameOf(d.to)} ${rupees(d.amount)}`)
    await navigator.clipboard.writeText([group.name, ...lines].join('\n'))
    setCopied(true)
  }

  return (
    <>
      <div className="stats">
        <div className="card"><small>Total spent</small><b>{rupees(total)}</b></div>
        <div className="card"><small>Members</small><b>{members.length}</b></div>
        <div className="card"><small>Pending payments</small><b>{debts.length}</b></div>
      </div>

      <div className="grid">
        <section className="card">
          <h2>💖 Balances</h2>
          {members.map(m => {
            const n = net(m.id)
            return (
              <div key={m.id}>
                <div className="row">
                  <span><Avatar name={m.name} />{m.name}</span>
                  <b className={n < 0 ? 'neg' : 'pos'}>{n < 0 ? 'owes ' : 'gets '}{rupees(Math.abs(n))}</b>
                </div>
                <div className={n < 0 ? 'bar neg' : 'bar pos'} style={{ width: `${Math.abs(n) / biggest * 100}%` }} />
              </div>
            )
          })}
          <form onSubmit={addMember}>
            {['name', 'email'].map(f => (
              <input key={f} type={f === 'email' ? 'email' : 'text'} placeholder={f} required value={person[f]}
                onChange={e => setPerson({ ...person, [f]: e.target.value })} />
            ))}
            <button disabled={busy}>Add member</button>
          </form>
        </section>

        <section className="card">
          <h2>💸 Settle up</h2>
          {debts.length === 0 && <p className="party">🎉 All settled. Friendship saved!</p>}
          {debts.map(d => (
            <div className="row" key={d.from + d.to}>
              <span>{nameOf(d.from)} → {nameOf(d.to)} <b>{rupees(d.amount)}</b></span>
              <button disabled={busy} onClick={() => send(base + '/settlements', d)}>Mark paid</button>
            </div>
          ))}
          {debts.length > 1 && <div className="row">
            <button disabled={busy} onClick={() => send(base + '/simplify', {})}>Simplify debts</button>
            <button className="tab" onClick={copySummary}>{copied ? 'Copied' : 'Copy summary'}</button>
          </div>}
        </section>

        {members.length > 0 && <ExpenseForm members={members} busy={busy} onSave={v => send(base + '/expenses', v)} />}

        <section className="card">
          <h2>🧾 Expenses</h2>
          {expenses.length === 0 && <p>No expenses yet. Add your first one.</p>}
          {expenses.map(x => (
            <div className="row" key={x.id}>
              <span>{x.description}<small> paid by {nameOf(x.paidBy)}</small></span>
              <b>{rupees(x.amount)}</b>
            </div>
          ))}
        </section>
      </div>
    </>
  )
}

function ExpenseForm({ members, onSave, busy }) {
  const empty = { description: '', amount: '', paidBy: '', splitType: 'EQUAL' }
  const [form, setForm] = useState(empty)
  const [shares, setShares] = useState({})
  const [skipped, setSkipped] = useState([])

  const set = e => setForm({ ...form, [e.target.name]: e.target.value })
  const people = members.filter(m => !skipped.includes(m.id))
  const target = form.splitType === 'PERCENTAGE' ? 100 : Number(form.amount || 0)
  const left = target - people.reduce((s, m) => s + Number(shares[m.id] || 0), 0)

  async function submit(e) {
    e.preventDefault()
    const ok = await onSave({
      ...form,
      paidBy: form.paidBy || members[0].id,
      participants: people.map(m => m.id),
      values: form.splitType === 'EQUAL' ? [] : people.map(m => Number(shares[m.id] || 0)),
    })
    if (ok) { setForm(empty); setShares({}); setSkipped([]) }
  }

  return (
    <section className="card">
      <h2>➕ Add an expense</h2>
      <form onSubmit={submit}>
        <input name="description" placeholder="What was it for?" required value={form.description} onChange={set} />
        <input name="amount" type="number" step="0.01" min="0.01" placeholder="Amount (₹)" required value={form.amount} onChange={set} />
        <label>Paid by <select name="paidBy" value={form.paidBy} onChange={set}>
          {members.map(m => <option key={m.id} value={m.id}>{m.name}</option>)}
        </select></label>
        <label>Split <select name="splitType" value={form.splitType} onChange={set}>
          <option value="EQUAL">Equally</option>
          <option value="EXACT">Exact amounts</option>
          <option value="PERCENTAGE">Percentages</option>
        </select></label>
        {members.map(m => (
          <div className="row full" key={m.id}>
            <label>
              <input type="checkbox" checked={!skipped.includes(m.id)}
                onChange={() => setSkipped(skipped.includes(m.id) ? skipped.filter(i => i !== m.id) : [...skipped, m.id])} />
              {m.name}
            </label>
            {form.splitType !== 'EQUAL' && !skipped.includes(m.id) && (
              <input type="number" step="0.01" min="0" aria-label={`Share for ${m.name}`} value={shares[m.id] || ''}
                onChange={e => setShares({ ...shares, [m.id]: e.target.value })} />
            )}
          </div>
        ))}
        {form.splitType !== 'EQUAL' && <small>Left to assign: {left.toFixed(2)}{form.splitType === 'PERCENTAGE' && '%'}</small>}
        <button disabled={busy}>Add expense</button>
      </form>
    </section>
  )
}
