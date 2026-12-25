
import { useState } from 'react'
import './CustomerReviewAnalysis.css'

function CustomerReviewAnalysis() {
  const [review, setReview] = useState('')
  const [reviews, setReviews] = useState([])

  function analyzeReview() {
    const text = review.trim()

    if (!text) {
      alert('Please enter a customer review.')
      return
    }

    const positiveWords = [
      'good', 'great', 'excellent', 'best', 'friendly',
      'amazing', 'satisfied', 'quality', 'fast', 'love',
      'nice', 'affordable', 'helpful', 'clean'
    ]

    const negativeWords = [
      'bad', 'poor', 'worst', 'slow', 'expensive',
      'rude', 'dirty', 'late', 'problem', 'disappointed',
      'terrible', 'unhappy', 'waste', 'delay'
    ]

    const words = text.toLowerCase().match(/[a-z]+/g) || []

    const positiveCount = words.filter(word =>
      positiveWords.includes(word)
    ).length

    const negativeCount = words.filter(word =>
      negativeWords.includes(word)
    ).length

    let sentiment = 'Neutral'

    if (positiveCount > negativeCount) {
      sentiment = 'Positive'
    } else if (negativeCount > positiveCount) {
      sentiment = 'Negative'
    }

    setReviews([
      ...reviews,
      {
        id: Date.now(),
        text,
        sentiment,
        positiveCount,
        negativeCount
      }
    ])

    setReview('')
  }

  const total = reviews.length
  const positive = reviews.filter(r => r.sentiment === 'Positive').length
  const negative = reviews.filter(r => r.sentiment === 'Negative').length
  const neutral = reviews.filter(r => r.sentiment === 'Neutral').length

  function percentage(count) {
    return total ? Math.round((count / total) * 100) : 0
  }

  return (
    <div className="review-page">
      <h1>Customer Review Analysis</h1>
      <p>Analyze customer feedback and understand customer satisfaction.</p>

      <div className="review-form">
        <label>Enter Customer Review</label>
        <textarea
          value={review}
          onChange={e => setReview(e.target.value)}
          placeholder="Example: The service was excellent and staff were friendly."
          rows="5"
        />

        <button onClick={analyzeReview}>Analyze Review</button>
      </div>

      <div className="review-summary">
        <div className="review-card">
          <h3>Total Reviews</h3>
          <h2>{total}</h2>
        </div>

        <div className="review-card">
          <h3>Positive</h3>
          <h2>{positive} ({percentage(positive)}%)</h2>
        </div>

        <div className="review-card">
          <h3>Negative</h3>
          <h2>{negative} ({percentage(negative)}%)</h2>
        </div>

        <div className="review-card">
          <h3>Neutral</h3>
          <h2>{neutral} ({percentage(neutral)}%)</h2>
        </div>
      </div>

      <div className="review-results">
        <h2>Analysis Results</h2>

        {reviews.length === 0 ? (
          <p>No reviews analyzed yet. Enter a review above to begin.</p>
        ) : (
          reviews.map(item => (
            <div className="review-item" key={item.id}>
              <p>{item.text}</p>
              <strong className={`sentiment ${item.sentiment.toLowerCase()}`}>
                {item.sentiment}
              </strong>
            </div>
          ))
        )}
      </div>
    </div>
  )
}

export default CustomerReviewAnalysis
