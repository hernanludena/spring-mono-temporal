import React, { useState } from 'react'
import { creditAPI } from '../services/api'

export default function ClientApply() {
  const [formData, setFormData] = useState({
    name: '',
    documentId: '',
    email: '',
    loanAmount: '',
    loanDuration: '',
    monthlyIncome: '',
  })
  const [applicationId, setApplicationId] = useState<string | null>(null)
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState<string | null>(null)

  const handleChange = (e: React.ChangeEvent<HTMLInputElement>) => {
    setFormData({
      ...formData,
      [e.target.name]: e.target.value,
    })
  }

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault()
    setLoading(true)
    setError(null)

    try {
      const response = await creditAPI.apply({
        ...formData,
        loanAmount: parseFloat(formData.loanAmount),
        loanDuration: parseInt(formData.loanDuration),
        monthlyIncome: parseFloat(formData.monthlyIncome),
      })

      setApplicationId(response.data.id)
      setFormData({
        name: '',
        documentId: '',
        email: '',
        loanAmount: '',
        loanDuration: '',
        monthlyIncome: '',
      })
    } catch (err: any) {
      setError(err.response?.data?.message || 'Failed to submit application')
    } finally {
      setLoading(false)
    }
  }

  return (
    <div>
      <h2>📝 Apply for Credit</h2>

      {applicationId ? (
        <div className="card success">
          <h3>✅ Application Submitted!</h3>
          <p><strong>Your Application ID:</strong></p>
          <code style={{ fontSize: '18px', fontWeight: 'bold', color: '#28a745' }}>
            {applicationId}
          </code>
          <p style={{ marginTop: '10px', fontSize: '14px' }}>
            Save this ID to check your application status. The operator will review your application within 48 hours.
          </p>
          <button onClick={() => setApplicationId(null)}>Submit Another Application</button>
        </div>
      ) : (
        <form onSubmit={handleSubmit} className="card">
          {error && <div className="error">{error}</div>}

          <div className="form-group">
            <label>Full Name</label>
            <input
              type="text"
              name="name"
              value={formData.name}
              onChange={handleChange}
              required
            />
          </div>

          <div className="form-group">
            <label>Document ID</label>
            <input
              type="text"
              name="documentId"
              value={formData.documentId}
              onChange={handleChange}
              required
            />
          </div>

          <div className="form-group">
            <label>Email</label>
            <input
              type="email"
              name="email"
              value={formData.email}
              onChange={handleChange}
              required
            />
          </div>

          <div className="form-group">
            <label>Loan Amount ($)</label>
            <input
              type="number"
              name="loanAmount"
              value={formData.loanAmount}
              onChange={handleChange}
              step="0.01"
              required
            />
          </div>

          <div className="form-group">
            <label>Loan Duration (months)</label>
            <input
              type="number"
              name="loanDuration"
              value={formData.loanDuration}
              onChange={handleChange}
              required
            />
          </div>

          <div className="form-group">
            <label>Monthly Income ($)</label>
            <input
              type="number"
              name="monthlyIncome"
              value={formData.monthlyIncome}
              onChange={handleChange}
              step="0.01"
              required
            />
          </div>

          <button type="submit" disabled={loading}>
            {loading ? 'Submitting...' : 'Submit Application'}
          </button>
        </form>
      )}
    </div>
  )
}
