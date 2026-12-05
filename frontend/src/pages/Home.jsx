import React from 'react';
import Header from '../components/Header';
import Hero from '../components/Hero';
import Problem from '../components/Problem';
import HowItWorks from '../components/HowItWorks';
import Services from '../components/Services';

const Home = () => {
  return (
    <div className="app-container">
      <Header />
      <Hero />
      <Problem />
      <HowItWorks />
      <Services />
    </div>
  );
};

export default Home;

