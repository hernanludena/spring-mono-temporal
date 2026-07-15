import React, { useState } from 'react'
import { creditAPI } from '../services/api'

export default function OperatorDashboard() {
  const [applicationId, setApplicationId] = useState('')
  const [selectedApp, setSelectedApp] = useState<any>(null)
  const [rejectionReason, setRejectionReason] = useState('')
  const [actionLoading, setActionLoading] = useState(false)
  const [message, setMessage] = useState<string | null>(null)

  const handleApprove = async () => {
    if (!selectedApp?.id) return

    setActionLoading(true)
    try {
      await creditAPI.approve(selectedApp.id)
      setMessage('✅ Application approved!')
      setSelectedApp(null)
      setApplicationId('')
    } catch (err) {
      setMessage('❌ Error approving application')
    } finally {
      setActionLoading(false)
    }
  }

  const handleReject = async () => {
    if (!selectedApp?.id) return

    setActionLoading(true)
    try {
      await creditAPI.reject(selectedApp.id, rejectionReason || 'Application does not meet criteria')
      setMessage('❌ Application rejected')
      setSelectedApp(null)
      setApplicationId('')
      setRejectionReason('')
    } catch (err) {
      setMessage('Error rejecting application')
    } finally {
      setActionLoading(false)
    }
  }

  const handleRequestDocs = async () => {
    if (!selectedApp?.id) return

    setActionLoading(true)
    try {
      await creditAPI.requestDocs(selectedApp.id)
      setMessage('📋 Request for more documents sent')
    } catch (err) {
      setMessage('Error requesting documents')
    } finally {
      setActionLoading(false)
    }
  }

  const handleLoadApplication = async () => {
    if (!applicationId) return

    try {
      const response = await creditAPI.getApplication(applicationId)
      setSelectedApp(response.data)
      setMessage(null)
    } catch (err) {
      setMessage('Application not found')
      setSelectedApp(null)
    }
  }

  return (
    <div>
      <h2>👨‍💼 Operator Dashboard</h2>

      {message && <div className={message.includes('Error') ? 'error' : 'success'}>{message}</div>}

      <div className="card">
        <h3>Search Application</h3>
        <div className="form-group">
          <label>Application ID</label>
          <input
            type="text"
            value={applicationId}
            onChange={(e) => setApplicationId(e.target.value)}
            placeholder="Enter application ID"
          />
        </div>
        <button onClick={handleLoadApplication}>Load Application</button>
      </div>

      {selectedApp && (
        <div className="card">
          <h3>Application Details</h3>
          <p><strong>Name:</strong> {selectedApp.name}</p>
          <p><strong>Document ID:</strong> {selectedApp.documentId}</p>
          <p><strong>Email:</strong> {selectedApp.email}</p>
          <p><strong>Loan Amount:</strong> ${selectedApp.loanAmount}</p>
          <p><strong>Loan Duration:</strong> {selectedApp.loanDuration} months</p>
          <p><strong>Monthly Income:</strong> ${selectedApp.monthlyIncome}</p>
          <p><strong>Credit Score:</strong> {selectedApp.creditScore}</p>
          <p><strong>Risk Level:</strong> {selectedApp.riskLevel}</p>
          <p><strong>Status:</strong> {selectedApp.status}</p>

          <hr style={{ margin: '20px 0' }} />

          <h3>Operator Actions</h3>

          {selectedApp.status === 'PENDING' && (
            <>
              <button
                onClick={handleApprove}
                disabled={actionLoading}
                style={{ marginRight: '10px' }}
              >
                ✅ Approve
              </button>

              <button
                onClick={handleRequestDocs}
                disabled={actionLoading}
                style={{ marginRight: '10px', backgroundColor: '#17a2b8' }}
              >
                📋 Request More Docs
              </button>

              <button
                onClick={handleReject}
                disabled={actionLoading}
                className="reject"
                style={{ marginRight: '10px' }}
              >
                ❌ Reject
              </button>

              {selectedApp.status === 'PENDING' && (
                <div className="form-group" style={{ marginTop: '10px' }}>
                  <label>Rejection Reason (optional)</label>
                  <textarea
                    value={rejectionReason}
                    onChange={(e) => setRejectionReason(e.target.value)}
                    placeholder="Enter reason for rejection"
                    style={{ width: '100%', minHeight: '80px' }}
                  />
                </div>
              )}
            </>
          )}

          {selectedApp.status !== 'PENDING' && (
            <p style={{ color: '#666', fontStyle: 'italic' }}>
              This application is no longer pending. Current status: {selectedApp.status}
            </p>
          )}
        </div>
      )}
    </div>
  )
}
