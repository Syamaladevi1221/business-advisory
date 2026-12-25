
import { useState } from "react";
import "./CompetitorAnalysis.css";

function CompetitorAnalysis() {
  const [businessType, setBusinessType] = useState("");
  const [location, setLocation] = useState("");
  const [analyzed, setAnalyzed] = useState(false);

  const competitors = [
    {
      name: "ABC Business",
      rating: "4.2/5",
      price: "₹200 - ₹500",
      strength: "Good customer service"
    },
    {
      name: "XYZ Business",
      rating: "3.8/5",
      price: "₹150 - ₹400",
      strength: "Affordable pricing"
    },
    {
      name: "City Business",
      rating: "4.5/5",
      price: "₹250 - ₹600",
      strength: "High customer satisfaction"
    }
  ];

  const handleAnalyze = (e) => {
    e.preventDefault();
    setAnalyzed(true);
  };

  return (
    <div className="competitor-page">

      <h1>Competitor Analysis</h1>

      <p>
        Analyze nearby competitors and understand their strengths,
        pricing and customer ratings.
      </p>

      <form className="competitor-form" onSubmit={handleAnalyze}>

        <label>Business Type</label>
        <input
          type="text"
          placeholder="Example: Restaurant"
          value={businessType}
          onChange={(e) => {
            setBusinessType(e.target.value);
            setAnalyzed(false);
          }}
          required
        />

        <label>Preferred Location</label>
        <input
          type="text"
          placeholder="Example: Nellore"
          value={location}
          onChange={(e) => {
            setLocation(e.target.value);
            setAnalyzed(false);
          }}
          required
        />

        <button type="submit">
          Analyze Competitors
        </button>

      </form>

      {analyzed && (
        <div className="competitor-results">

          <h2>Competitor Results</h2>

          <p>
            Sample competitors for {businessType} in {location}
          </p>

          <div className="competitor-cards">

            {competitors.map((item, index) => (
              <div className="competitor-card" key={index}>

                <h3>{item.name}</h3>

                <p>
                  <strong>Rating:</strong> {item.rating}
                </p>

                <p>
                  <strong>Price:</strong> {item.price}
                </p>

                <p>
                  <strong>Strength:</strong> {item.strength}
                </p>

              </div>
            ))}

          </div>

          <p>
            Note: These are demonstration results, not live competitor data.
          </p>

        </div>
      )}

    </div>
  );
}

export default CompetitorAnalysis;
