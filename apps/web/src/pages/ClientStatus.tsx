import React, { useState, useEffect } from 'react'
import { creditAPI } from '../services/api'

export default function ClientStatus() {
  const [applicationId, setApplicationId] = useState('')
  const [status, setStatus] = useState<any>(null)
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [polling, setPolling] = useState(false)

  const fetchStatus = async (id: string) => {
    if (!id) return

    setLoading(true)
    setError(null)

    try {
      const response = await creditAPI.getStatus(id)
      setStatus(response.data)
    } catch (err: any) {
      setError('Application not found or error retrieving status')
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    if (!polling || !applicationId) return

    const interval = setInterval(() => {
      fetchStatus(applicationId)
    }, 2000)

    return () => clearInterval(interval)
  }, [polling, applicationId])

  const getStatusBadgeClass = (status: string) => {
    switch (status) {
      case 'PENDING':
        return 'pending'
      case 'APPROVED':
        return 'approved'
      case 'DISBURSED':
        return 'disbursed'
      case 'REJECTED':
        return 'rejected'
      default:
        return 'pending'
    }
  }

  return (
    <div>
      <h2>📊 Check Your Application Status</h2>

      <div className="card">
        <div className="form-group">
          <label>Application ID</label>
          <input
            type="text"
            value={applicationId}
            onChange={(e) => setApplicationId(e.target.value)}
            placeholder="Paste your application ID here"
          />
        </div>

        <button onClick={() => fetchStatus(applicationId)}>
          {loading ? 'Loading...' : 'Check Status'}
        </button>

        {status && (
          <button
            onClick={() => setPolling(!polling)}
            style={{ marginLeft: '10px', backgroundColor: polling ? '#dc3545' : '#28a745' }}
          >
            {polling ? 'Stop Polling' : 'Auto Refresh (2s)'}
          </button>
        )}

        {error && <div className="error">{error}</div>}
      </div>

      {status && (
        <div className="card">
          <h3>Application Status</h3>
          <p>
            <strong>Status:</strong>{' '}
            <span className={`badge ${getStatusBadgeClass(status.status)}`}>
              {status.status}
            </span>
          </p>
          <p><strong>Credit Score:</strong> {status.creditScore}</p>
          {status.rejectionReason && (
            <p><strong>Rejection Reason:</strong> {status.rejectionReason}</p>
          )}
          <p><strong>Last Updated:</strong> {new Date(status.statusUpdatedAt).toLocaleString()}</p>
        </div>
      )}
    </div>
  )
}
