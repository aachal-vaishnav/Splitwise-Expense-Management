import { useEffect, useState } from 'react'

// fetch() sends an HTTP request. async/await waits for the reply without freezing the page.
async function api(path, body) {
  const res = await fetch('/api' + path, body === undefined ? {} : {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(body),
  })
  const data = await res.json()
  if (!res.ok) throw new Error(data.message || 'Request failed. Check your input.')
  return data
}

// A COMPONENT is a function that returns UI. STATE (useState) is data that,
// when changed, makes React redraw the screen.
export default function App() {
  const [groups, setGroups] = useState([])
  const [activeId, setActiveId] = useState('')
  const [error, setError] = useState('')

  // useEffect with [] runs once, when the page first opens.
  useEffect(() => {
    api('/groups').then(setGroups).catch(e => setError(e.message))
  }, [])

  const group = groups.find(g => g.id === activeId) || groups[0]

  // One helper for every change: call the API, then replace that group in state.
  async function send(path, body) {
    try {
      const updated = await api(path, body)
      setGroups(old => old.some(g => g.id === updated.id)
        ? old.map(g => (g.id === updated.id ? updated : g))
        : [...old, updated])
      setActiveId(updated.id)
      setError('')
      return true
    } catch (e) {
      setError(e.message)
      return false
    }
  }

  return (
    <main>
      <h1>Hisaab</h1>
      <p>Split group expenses and see who pays whom. This is a demo, so use made-up details.</p>
      {error && <p className="error" role="alert">{error}</p>}

      <section>
        <h2>Groups</h2>
        {groups.map(g => ( // "key" helps React track each item in a list
          <button key={g.id} className={g === group ? 'tab on' : 'tab'} onClick={() => setActiveId(g.id)}>{g.name}</button>
        ))}
        <SimpleForm fields={['name']} label="Create group" onSave={v => send('/groups', v)} />
      </section>

      {/* key={group.id} resets the forms when you switch groups */}
      {group && <GroupScreen key={group.id} group={group} send={send} />}
    </main>
  )
}

// PROPS are the inputs a parent passes to a child component. This form is reused twice.
function SimpleForm({ fields, label, onSave }) {
  const [values, setValues] = useState({})
  async function submit(e) {
    e.preventDefault() // stop the browser from reloading the page
    if (await onSave(values)) setValues({})
  }
  return (
    <form onSubmit={submit}>
      {fields.map(f => (
        // CONTROLLED INPUT: React state holds what is typed.
        <input key={f} placeholder={f} required value={values[f] || ''}
          onChange={e => setValues({ ...values, [f]: e.target.value })} />
      ))}
      <button>{label}</button>
    </form>
  )
}

function GroupScreen({ group, send }) {
  const base = `/groups/${group.id}`
  const nameOf = id => group.members.find(m => m.id === id)?.name
  return (
    <>
      <section>
        <h2>Members</h2>
        <p>{group.members.map(m => m.name).join(', ') || 'Add at least two people.'}</p>
        <SimpleForm fields={['name', 'email']} label="Add member" onSave={v => send(base + '/members', v)} />
      </section>

      {group.members.length > 0 && <ExpenseForm members={group.members} onSave={v => send(base + '/expenses', v)} />}

      <section>
        <h2>Who pays whom</h2>
        {group.debts.length === 0 && <p>Everyone is settled.</p>}
        {group.debts.map(d => (
          <div className="row" key={d.from + d.to}>
            <span>{nameOf(d.from)} pays {nameOf(d.to)} <strong>₹{d.amount.toFixed(2)}</strong></span>
            <button onClick={() => send(base + '/settlements', d)}>Mark paid</button>
          </div>
        ))}
        {group.debts.length > 1 && <button onClick={() => send(base + '/simplify', {})}>Simplify debts</button>}
      </section>

      <section>
        <h2>Expenses</h2>
        {group.expenses.map(x => (
          <div className="row" key={x.id}>
            <span>{x.description}, paid by {nameOf(x.paidBy)}</span>
            <strong>₹{x.amount.toFixed(2)}</strong>
          </div>
        ))}
      </section>
    </>
  )
}

function ExpenseForm({ members, onSave }) {
  const empty = { description: '', amount: '', paidBy: '', splitType: 'EQUAL' }
  const [form, setForm] = useState(empty)
  const [shares, setShares] = useState({}) // memberId -> exact amount or percent
  const [skipped, setSkipped] = useState([]) // members left out of this expense

  const set = e => setForm({ ...form, [e.target.name]: e.target.value })
  const people = members.filter(m => !skipped.includes(m.id))

  async function submit(e) {
    e.preventDefault()
    const ok = await onSave({
      ...form, // SPREAD: copy all properties of form
      paidBy: form.paidBy || members[0].id,
      participants: people.map(m => m.id),
      values: form.splitType === 'EQUAL' ? [] : people.map(m => Number(shares[m.id] || 0)),
    })
    if (ok) { setForm(empty); setShares({}); setSkipped([]) }
  }

  return (
    <section>
      <h2>Add an expense</h2>
      <form onSubmit={submit}>
        <input name="description" placeholder="what was it for?" required value={form.description} onChange={set} />
        <input name="amount" type="number" step="0.01" min="0.01" placeholder="amount (₹)" required value={form.amount} onChange={set} />
        <label>Paid by
          <select name="paidBy" value={form.paidBy} onChange={set}>
            {members.map(m => <option key={m.id} value={m.id}>{m.name}</option>)}
          </select>
        </label>
        <label>Split
          <select name="splitType" value={form.splitType} onChange={set}>
            <option value="EQUAL">Equally</option>
            <option value="EXACT">Exact amounts</option>
            <option value="PERCENTAGE">Percentages</option>
          </select>
        </label>
        {members.map(m => (
          <div className="row" key={m.id}>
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
        <button>Add expense</button>
      </form>
    </section>
  )
}
