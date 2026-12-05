import React from 'react';
import { CheckCircle2 } from 'lucide-react';

const ServiceCard = ({ icon: Icon, title, description, isAvailable, availableText, comingSoonText, onClick }) => {
  return (
    <div 
      className={`service-card ${isAvailable ? 'available' : ''} ${onClick ? 'clickable' : ''}`}
      onClick={onClick}
      role={onClick ? "button" : undefined}
      tabIndex={onClick ? 0 : undefined}
    >
      <div className="service-icon">
        <Icon size={24} />
      </div>
      <h3>{title}</h3>
      <p>{description}</p>
      <div className={`status-badge ${isAvailable ? 'available' : 'coming-soon'}`}>
        {isAvailable && <CheckCircle2 size={14} />} 
        {isAvailable ? availableText : comingSoonText}
      </div>
    </div>
  );
};

export default ServiceCard;
