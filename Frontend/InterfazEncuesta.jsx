import { useEffect, useState } from "react";

function App() {
  const [survey, setSurvey] = useState(null);
  const [currentQuestion, setCurrentQuestion] = useState(0);
  const [answers, setAnswers] = useState({});
  const [finished, setFinished] = useState(false);

useEffect(() => {

  const mockSurvey = {
    questions: [
      {
        id: 1,
        text: "¿Cuál es tu lenguaje favorito?",
        options: ["Java", "JavaScript", "Python", "C++"]
      },
      {
        id: 2,
        text: "¿Te gusta React?",
        options: ["Sí", "No"]
      },
      {
        id: 3,
        text: "¿Qué backend preferís?",
        options: ["Spring Boot", "Node.js", "Django"]
      }
    ]
  };

  setTimeout(() => {
    setSurvey(mockSurvey);
  }, 500);

}, []);
  if (!survey) {
    return <h1>Cargando encuesta...</h1>;
  }

  const question = survey.questions[currentQuestion];

  const handleAnswer = (value) => {
    setAnswers({
      ...answers,
      [question.id]: value,
    });
  };

  const nextQuestion = () => {
    if (currentQuestion < survey.questions.length - 1) {
      setCurrentQuestion(currentQuestion + 1);
    } else {
      submitSurvey();
    }
  };

  const previousQuestion = () => {
    if (currentQuestion > 0) {
      setCurrentQuestion(currentQuestion - 1);
    }
  };

const submitSurvey = async () => {

  console.log("Respuestas enviadas:");
  console.log(answers);

  setFinished(true);
};

  if (finished) {
    return (
      <div className="container">
        <h1>Encuesta completada</h1>
        <p>Gracias por responder.</p>
      </div>
    );
  }

  return (
    <div className="container">
      <div className="card">
        <h2>
          Pregunta {currentQuestion + 1} de {survey.questions.length}
        </h2>

        <h1>{question.text}</h1>

        <div className="options">
          {question.options.map((option) => (
            <button
              key={option}
              className={
                answers[question.id] === option
                  ? "option selected"
                  : "option"
              }
              onClick={() => handleAnswer(option)}
            >
              {option}
            </button>
          ))}
        </div>

        <div className="navigation">
          <button
            onClick={previousQuestion}
            disabled={currentQuestion === 0}
          >
            Anterior
          </button>

          <button
            onClick={nextQuestion}
            disabled={!answers[question.id]}
          >
            {currentQuestion === survey.questions.length - 1
              ? "Finalizar"
              : "Siguiente"}
          </button>
        </div>
      </div>
    </div>
  );
}

export default App;