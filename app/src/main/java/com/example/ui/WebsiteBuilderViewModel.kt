package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.WebsiteProject
import com.example.data.WebsiteProjectRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class WebsiteBuilderViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: WebsiteProjectRepository

    val allProjects: StateFlow<List<WebsiteProject>>
    
    private val _currentProject = MutableStateFlow<WebsiteProject?>(null)
    val currentProject: StateFlow<WebsiteProject?> = _currentProject.asStateFlow()

    // Editor field states
    private val _htmlCode = MutableStateFlow("")
    val htmlCode: StateFlow<String> = _htmlCode.asStateFlow()

    private val _cssCode = MutableStateFlow("")
    val cssCode: StateFlow<String> = _cssCode.asStateFlow()

    private val _jsCode = MutableStateFlow("")
    val jsCode: StateFlow<String> = _jsCode.asStateFlow()

    // Compiled output to feed into the WebView
    private val _compiledHtml = MutableStateFlow("")
    val compiledHtml: StateFlow<String> = _compiledHtml.asStateFlow()

    init {
        val database = AppDatabase.getDatabase(application)
        repository = WebsiteProjectRepository(database.websiteProjectDao())
        
        allProjects = repository.allProjects
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = emptyList()
            )

        // Preload standard or latest project on startup
        viewModelScope.launch {
            allProjects.firstOrNull()?.let { projects ->
                if (projects.isEmpty()) {
                    // Create default demo project
                    createDefaultProject()
                } else {
                    loadProject(projects.first())
                }
            } ?: run {
                createDefaultProject()
            }
        }
    }

    private suspend fun createDefaultProject() {
        val defaultProject = WebsiteProject(
            name = "My First Website",
            htmlCode = "<h1>Hello World</h1>\n<p>Welcome to Ritesh Website Builder. Edit this HTML, add some styles in CSS, and run!</p>\n\n<button onclick=\"sayHello()\" class=\"neon-btn\">Click Me!</button>\n<p id=\"msg\"></p>",
            cssCode = "body {\n  background: #111827;\n  color: #f3f4f6;\n  font-family: 'Segoe UI', Tahoma, Geneva, Verdana, sans-serif;\n  text-align: center;\n  padding-top: 50px;\n}\n\nh1 {\n  color: #38bdf8;\n  font-size: 3rem;\n  margin-bottom: 20px;\n}\n\np {\n  color: #9ca3af;\n  font-size: 1.2rem;\n}\n\n.neon-btn {\n  margin-top: 30px;\n  padding: 12px 24px;\n  background: transparent;\n  border: 2px solid #38bdf8;\n  color: #38bdf8;\n  border-radius: 8px;\n  font-size: 1rem;\n  cursor: pointer;\n  transition: all 0.3s ease;\n}\n\n.neon-btn:hover {\n  background: #38bdf8;\n  color: #111827;\n  box-shadow: 0 0 15px rgba(56, 189, 248, 0.5);\n}",
            jsCode = "function sayHello() {\n  console.log(\"Button Clicked!\");\n  const msg = document.getElementById('msg');\n  msg.innerText = \"Hello from JavaScript! Loaded successfully at \" + new Date().toLocaleTimeString();\n  msg.style.color = '#00ff88';\n  msg.style.fontSize = '1.1rem';\n  msg.style.marginTop = '15px';\n}\nconsole.log(\"Website Loaded successfully\");"
        )
        val id = repository.insertProject(defaultProject)
        val projectWithId = defaultProject.copy(id = id.toInt())
        loadProject(projectWithId)
    }

    fun loadProject(project: WebsiteProject) {
        _currentProject.value = project
        _htmlCode.value = project.htmlCode
        _cssCode.value = project.cssCode
        _jsCode.value = project.jsCode
        compileCode(project.htmlCode, project.cssCode, project.jsCode)
    }

    fun updateHtml(code: String) {
        _htmlCode.value = code
        saveCurrentState()
    }

    fun updateCss(code: String) {
        _cssCode.value = code
        saveCurrentState()
    }

    fun updateJs(code: String) {
        _jsCode.value = code
        saveCurrentState()
    }

    private fun saveCurrentState() {
        val proj = _currentProject.value ?: return
        val updated = proj.copy(
            htmlCode = _htmlCode.value,
            cssCode = _cssCode.value,
            jsCode = _jsCode.value,
            lastModified = System.currentTimeMillis()
        )
        _currentProject.value = updated
        viewModelScope.launch {
            repository.updateProject(updated)
        }
    }

    fun createNewProject(name: String) {
        viewModelScope.launch {
            val newProj = WebsiteProject(
                name = name,
                htmlCode = "<h1>$name</h1>\n<p>This is your new project. Customize it to your liking!</p>",
                cssCode = "body {\n  background: #0f172a;\n  color: #ffffff;\n  font-family: Arial, sans-serif;\n  padding: 40px;\n  text-align: center;\n}",
                jsCode = "console.log('$name loaded');"
            )
            val id = repository.insertProject(newProj)
            val projectWithId = newProj.copy(id = id.toInt())
            loadProject(projectWithId)
        }
    }

    fun loadTemplate(templateType: String) {
        val (html, css, js) = when (templateType) {
            "neon_counter" -> Triple(
                "<h2>Neon Click Counter</h2>\n<div class=\"counter-container\">\n  <div id=\"counter-value\">0</div>\n  <div class=\"btn-group\">\n    <button onclick=\"decrement()\">- Decrease</button>\n    <button onclick=\"increment()\">+ Increase</button>\n  </div>\n</div>",
                "body {\n  background-color: #030712;\n  color: #fff;\n  font-family: 'Courier New', monospace;\n  display: flex;\n  flex-direction: column;\n  justify-content: center;\n  align-items: center;\n  min-height: 80vh;\n  margin: 0;\n}\n\nh2 {\n  color: #f43f5e;\n  text-shadow: 0 0 10px rgba(244, 63, 94, 0.6);\n  margin-bottom: 40px;\n}\n\n.counter-container {\n  border: 2px solid #3b82f6;\n  border-radius: 16px;\n  padding: 40px;\n  box-shadow: 0 0 20px rgba(59, 130, 246, 0.3);\n  background: #111827;\n  text-align: center;\n}\n\n#counter-value {\n  font-size: 5rem;\n  font-weight: bold;\n  color: #10b981;\n  text-shadow: 0 0 15px rgba(16, 185, 129, 0.6);\n  margin-bottom: 20px;\n}\n\nbutton {\n  background: transparent;\n  border: 1px solid #f43f5e;\n  color: #f43f5e;\n  padding: 10px 20px;\n  font-size: 1rem;\n  border-radius: 8px;\n  font-weight: bold;\n  cursor: pointer;\n  margin: 0 10px;\n  transition: all 0.2s;\n}\n\nbutton:hover {\n  background: #f43f5e;\n  color: #000;\n  box-shadow: 0 0 10px rgba(244, 63, 94, 0.6);\n}",
                "let count = 0;\nfunction increment() {\n  count++;\n  document.getElementById('counter-value').innerText = count;\n}\nfunction decrement() {\n  if (count > 0) {\n    count--;\n    document.getElementById('counter-value').innerText = count;\n  }\n}"
            )
            "rainbow_bg" -> Triple(
                "<h1>Infinite Color Rainbow</h1>\n<p>Tap the button to start the disco background animation!</p>\n<button id=\"discoBtn\" onclick=\"toggleDisco()\">Start Animation</button>",
                "body {\n  background-color: #1e293b;\n  color: white;\n  font-family: sans-serif;\n  display: flex;\n  flex-direction: column;\n  justify-content: center;\n  align-items: center;\n  min-height: 80vh;\n  transition: background-color 0.8s ease;\n  margin: 0;\n}\n\nh1 {\n  margin-bottom: 10px;\n  text-align: center;\n}\n\np {\n  color: #cbd5e1;\n  margin-bottom: 30px;\n}\n\nbutton {\n  padding: 15px 30px;\n  font-size: 1.1rem;\n  font-weight: bold;\n  background: #8b5cf6;\n  color: white;\n  border: none;\n  border-radius: 12px;\n  cursor: pointer;\n  box-shadow: 0 4px 6px -1px rgba(0, 0, 0, 0.1);\n}\n\nbutton.active {\n  background: #ef4444;\n}"
                ,
                "let discoInterval = null;\nfunction toggleDisco() {\n  const btn = document.getElementById('discoBtn');\n  if (discoInterval) {\n    clearInterval(discoInterval);\n    discoInterval = null;\n    btn.innerText = 'Start Animation';\n    btn.classList.remove('active');\n    document.body.style.backgroundColor = '#1e293b';\n  } else {\n    btn.innerText = 'Stop Animation';\n    btn.classList.add('active');\n    discoInterval = setInterval(() => {\n      const colors = ['#ef4444', '#f97316', '#eab308', '#22c55e', '#06b6d4', '#3b82f6', '#8b5cf6', '#ec4899'];\n      const randomColor = colors[Math.floor(Math.random() * colors.length)];\n      document.body.style.backgroundColor = randomColor;\n    }, 1000);\n  }\n}"
            )
            "simple_list" -> Triple(
                "<h2>Interactive Todo List</h2>\n<div class=\"todo-box\">\n  <div class=\"add-area\">\n    <input type=\"text\" id=\"todoInput\" placeholder=\"Add a new task...\">\n    <button onclick=\"addTask()\">Add</button>\n  </div>\n  <ul id=\"todoList\"></ul>\n</div>",
                "body {\n  background: #f1f5f9;\n  color: #334155;\n  font-family: Helvetica, Arial, sans-serif;\n  padding: 24px;\n}\n\nh2 {\n  text-align: center;\n  color: #4f46e5;\n}\n\n.todo-box {\n  background: white;\n  max-width: 400px;\n  margin: 20px auto;\n  padding: 20px;\n  border-radius: 12px;\n  box-shadow: 0 4px 6px -1px rgb(0,0,0,0.1);\n}\n\n.add-area {\n  display: flex;\n  gap: 10px;\n  margin-bottom: 20px;\n}\n\ninput {\n  flex: 1;\n  padding: 10px;\n  border: 1px solid #cbd5e1;\n  border-radius: 6px;\n  outline: none;\n}\n\nbutton {\n  background: #4f46e5;\n  color: white;\n  border: none;\n  padding: 10px 18px;\n  border-radius: 6px;\n  font-weight: bold;\n  cursor: pointer;\n}\n\nul {\n  list-style: none;\n  padding: 0;\n  margin: 0;\n}\n\nli {\n  padding: 12px;\n  background: #f8fafc;\n  border-bottom: 1px solid #e2e8f0;\n  display: flex;\n  justify-content: space-between;\n  align-items: center;\n  border-radius: 4px;\n  margin-bottom: 8px;\n}\n\n/* Transition effects */\n.todo-delete {\n  color: red;\n  cursor: pointer;\n  font-weight: bold;\n}"
                ,
                "function addTask() {\n  const input = document.getElementById('todoInput');\n  const text = input.value.trim();\n  if (text === '') return;\n  \n  const li = document.createElement('li');\n  li.innerHTML = '<span>' + text + '</span><span class=\"todo-delete\" onclick=\"this.parentElement.remove()\">×</span>';\n  document.getElementById('todoList').appendChild(li);\n  input.value = '';\n}"
            )
            else -> Triple("", "", "")
        }

        _htmlCode.value = html
        _cssCode.value = css
        _jsCode.value = js
        saveCurrentState()
        compileCode(html, css, js)
    }

    fun deleteProject(project: WebsiteProject) {
        viewModelScope.launch {
            repository.deleteProject(project)
            val projects = repository.allProjects.firstOrNull() ?: emptyList()
            if (projects.isEmpty() || projects.size <= 1 && projects.firstOrNull()?.id == project.id) {
                createDefaultProject()
            } else {
                val rem = projects.firstOrNull { it.id != project.id }
                if (rem != null) {
                    loadProject(rem)
                } else {
                    createDefaultProject()
                }
            }
        }
    }

    fun compileCode(html: String, css: String, js: String) {
        val combined = """
            <!DOCTYPE html>
            <html lang="en">
            <head>
                <meta charset="UTF-8">
                <meta name="viewport" content="width=device-width, initial-scale=1.0">
                <style>
                    $css
                </style>
            </head>
            <body>
                $html
                
                <script>
                    try {
                        $js
                    } catch (e) {
                        console.error("JavaScript Error: " + e.message);
                    }
                </script>
            </body>
            </html>
        """.trimIndent()
        _compiledHtml.value = combined
    }
}
