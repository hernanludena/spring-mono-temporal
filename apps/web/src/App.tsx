import React from 'react'
import { BrowserRouter as Router, Routes, Route, Link } from 'react-router-dom'
import ClientApply from './pages/ClientApply'
import ClientStatus from './pages/ClientStatus'
import OperatorDashboard from './pages/OperatorDashboard'

function App() {
  return (
    <Router>
      <nav>
        <Link to="/">Apply for Credit</Link>
        <Link to="/status">Check Status</Link>
        <Link to="/operator">Operator Dashboard</Link>
      </nav>

      <div className="container">
        <div className="header">
          <h1>💳 Credit Approval System</h1>
          <p>Powered by Temporal Workflow Engine</p>
        </div>

        <Routes>
          <Route path="/" element={<ClientApply />} />
          <Route path="/status" element={<ClientStatus />} />
          <Route path="/operator" element={<OperatorDashboard />} />
        </Routes>
      </div>
    </Router>
  )
}

export default App
