
import { useState } from 'react'
import './BusinessInput.css'

function BusinessInput() {
  const [formData, setFormData] = useState({
    businessType: '',
    businessIdea: '',
    budget: '',
    location: '',
    customers: '',
    price: '',
    skills: '',
    interests: ''
  })

  const [message, setMessage] = useState('')

  function handleChange(event) {
    setFormData({
      ...formData,
      [event.target.name]: event.target.value
    })
  }

  function handleSubmit(event) {
    event.preventDefault()
    setMessage('Your business details have been submitted successfully!')
    console.log(formData)
  }

  return (
    <div className="business-input-page">
      <div className="page-heading">
        <h1>Business Input</h1>
        <p>Enter your details to discover suitable business opportunities.</p>
      </div>

      <form className="business-form" onSubmit={handleSubmit}>

        <h2>Business Information</h2>

        <label>Business Type</label>
        <select name="businessType" value={formData.businessType}
          onChange={handleChange} required>
          <option value="">Select business type</option>
          <option>Restaurant</option>
          <option>Retail Shop</option>
          <option>Educational Institute</option>
          <option>Healthcare</option>
          <option>Technology</option>
          <option>Other</option>
        </select>

        <label>Business Idea</label>
        <textarea name="businessIdea" value={formData.businessIdea}
          onChange={handleChange} placeholder="Describe your business idea"
          required />

        <label>Available Budget (₹)</label>
        <input type="number" name="budget" value={formData.budget}
          onChange={handleChange} placeholder="Enter your budget" min="1"
          required />

        <label>Preferred Location</label>
        <input type="text" name="location" value={formData.location}
          onChange={handleChange} placeholder="Enter city or area" required />

        <label>Target Customers</label>
        <input type="text" name="customers" value={formData.customers}
          onChange={handleChange} placeholder="Example: Students, families"
          required />

        <label>Expected Product / Service Price (₹)</label>
        <input type="number" name="price" value={formData.price}
          onChange={handleChange} placeholder="Enter expected price" min="1"
          required />

        <label>Your Skills</label>
        <textarea name="skills" value={formData.skills}
          onChange={handleChange} placeholder="Enter your skills" />

        <label>Your Interests</label>
        <textarea name="interests" value={formData.interests}
          onChange={handleChange} placeholder="Enter your interests" />

        <button type="submit">Submit Business Details</button>

        {message && <p className="success-message">{message}</p>}

      </form>
    </div>
  )
}

export default BusinessInput
