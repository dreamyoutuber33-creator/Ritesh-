package com.example.ui

import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.WebsiteProject
import kotlinx.coroutines.launch
import kotlin.math.max

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WebsiteBuilderScreen(
    viewModel: WebsiteBuilderViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // Screen states
    val allProjects by viewModel.allProjects.collectAsStateWithLifecycle()
    val currentProject by viewModel.currentProject.collectAsStateWithLifecycle()
    val htmlCode by viewModel.htmlCode.collectAsStateWithLifecycle()
    val cssCode by viewModel.cssCode.collectAsStateWithLifecycle()
    val jsCode by viewModel.jsCode.collectAsStateWithLifecycle()
    val compiledHtml by viewModel.compiledHtml.collectAsStateWithLifecycle()

    // Dialog state management
    var showCreateDialog by remember { mutableStateOf(false) }
    var createNameInput by remember { mutableStateOf("") }
    var showProjectsDialog by remember { mutableStateOf(false) }
    var showTemplatesDialog by remember { mutableStateOf(false) }

    // Tab state (0 for Editor, 1 for Preview)
    var selectedTopTab by remember { mutableIntStateOf(0) }
    
    // Sub-tab selection for editor (0 = HTML, 1 = CSS, 2 = JS)
    var selectedEditorTab by remember { mutableIntStateOf(0) }

    // Combined screen scaffolding
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isWideScreen = maxWidth >= 800.dp

        Scaffold(
            topBar = {
                CenterAlignedTopAppBar(
                    title = {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "Ritesh Web Builder",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp
                                )
                            )
                            currentProject?.let {
                                Text(
                                    text = it.name,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                )
                            }
                        }
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = { showProjectsDialog = true },
                            modifier = Modifier.testTag("projects_menu_button")
                        ) {
                            Icon(Icons.Filled.Folder, contentDescription = "Saved Websites Repository")
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = { showTemplatesDialog = true },
                            modifier = Modifier.testTag("templates_button")
                        ) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = "Preloaded Web Templates")
                        }
                        IconButton(
                            onClick = {
                                viewModel.createNewProject("Project ${allProjects.size + 1}")
                                Toast.makeText(context, "New Project Created", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.testTag("quick_new_button")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = "Quick New Project")
                        }
                    },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    )
                )
            },
            floatingActionButton = {
                // Compile and Switch/Refresh Play Button
                if (!isWideScreen) {
                    ExtendedFloatingActionButton(
                        onClick = {
                            viewModel.compileCode(htmlCode, cssCode, jsCode)
                            selectedTopTab = 1 // Switch to Live Preview tab
                            Toast.makeText(context, "Website Compiled & Ran", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier
                            .navigationBarsPadding()
                            .testTag("compile_and_run_fab"),
                        containerColor = MaterialTheme.colorScheme.secondary,
                        contentColor = Color.Black
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Run Website", fontWeight = FontWeight.Bold)
                    }
                }
            },
            bottomBar = {
                // If it's a small screen, offer the Top/Bottom tabs
                if (!isWideScreen) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.background,
                        tonalElevation = 4.dp
                    ) {
                        NavigationBarItem(
                            selected = selectedTopTab == 0,
                            onClick = { selectedTopTab = 0 },
                            icon = { Icon(Icons.Filled.Code, contentDescription = "Editor Tab") },
                            label = { Text("Code Editor") },
                            modifier = Modifier.testTag("nav_editor_tab")
                        )
                        NavigationBarItem(
                            selected = selectedTopTab == 1,
                            onClick = {
                                viewModel.compileCode(htmlCode, cssCode, jsCode)
                                selectedTopTab = 1
                            },
                            icon = { Icon(Icons.Filled.Visibility, contentDescription = "Live Preview Tab") },
                            label = { Text("Live Preview") },
                            modifier = Modifier.testTag("nav_preview_tab")
                        )
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .background(MaterialTheme.colorScheme.background)
            ) {
                if (isWideScreen) {
                    // Wide layout: side-by-side panels
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Left Pane: Editor with HTML/CSS/JS Sub-tabs
                        Card(
                            modifier = Modifier
                                .weight(1.1f)
                                .fillMaxHeight(),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surface
                            ),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                        ) {
                            Column(modifier = Modifier.fillMaxSize()) {
                                EditorSubTabBar(
                                    selectedTab = selectedEditorTab,
                                    onTabSelected = { selectedEditorTab = it }
                                )
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth()
                                ) {
                                    CodeInputArea(
                                        tabIndex = selectedEditorTab,
                                        html = htmlCode,
                                        css = cssCode,
                                        js = jsCode,
                                        onHtmlChange = { viewModel.updateHtml(it) },
                                        onCssChange = { viewModel.updateCss(it) },
                                        onJsChange = { viewModel.updateJs(it) }
                                    )
                                }
                                Button(
                                    onClick = {
                                        viewModel.compileCode(htmlCode, cssCode, jsCode)
                                        Toast.makeText(context, "Render updated!", Toast.LENGTH_SHORT).show()
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp)
                                        .height(50.dp)
                                        .testTag("wide_run_button"),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.secondary,
                                        contentColor = Color.Black
                                    ),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Run Render", fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                                }
                            }
                        }

                        // Right Pane: Live preview
                        Card(
                            modifier = Modifier
                                .weight(0.9f)
                                .fillMaxHeight(),
                            colors = CardDefaults.cardColors(
                                containerColor = Color.White
                            ),
                            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(modifier = Modifier.fillMaxSize()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(Color(0xFFF1F5F9))
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(RoundedCornerShape(50))
                                                .background(Color(0xFFEF4444))
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(RoundedCornerShape(50))
                                                .background(Color(0xFFF59E0B))
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(RoundedCornerShape(50))
                                                .background(Color(0xFF10B981))
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(
                                            text = "Live Sandbox Render",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF64748B)
                                        )
                                    }
                                    Icon(
                                        Icons.Filled.Refresh,
                                        contentDescription = "Refresh Render Preview",
                                        tint = Color(0xFF64748B),
                                        modifier = Modifier
                                            .size(20.dp)
                                            .clickable {
                                                viewModel.compileCode(htmlCode, cssCode, jsCode)
                                            }
                                    )
                                }
                                Box(modifier = Modifier.weight(1f)) {
                                    SandboxWebPreview(htmlContent = compiledHtml)
                                }
                            }
                        }
                    }
                } else {
                    // Compact sliding tabs layout
                    Crossfade(targetState = selectedTopTab, label = "tab_fade") { tab ->
                        when (tab) {
                            0 -> {
                                // Code Editor Block
                                Column(modifier = Modifier.fillMaxSize()) {
                                    EditorSubTabBar(
                                        selectedTab = selectedEditorTab,
                                        onTabSelected = { selectedEditorTab = it }
                                    )
                                    Box(modifier = Modifier.weight(1f)) {
                                        CodeInputArea(
                                            tabIndex = selectedEditorTab,
                                            html = htmlCode,
                                            css = cssCode,
                                            js = jsCode,
                                            onHtmlChange = { viewModel.updateHtml(it) },
                                            onCssChange = { viewModel.updateCss(it) },
                                            onJsChange = { viewModel.updateJs(it) }
                                        )
                                    }
                                }
                            }
                            1 -> {
                                // Live Preview Block
                                Column(modifier = Modifier.fillMaxSize()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(MaterialTheme.colorScheme.surfaceVariant)
                                            .padding(horizontal = 14.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                Icons.Filled.Language,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = "Sandbox Environment",
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onBackground
                                                )
                                            )
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                            // Quick Refresh
                                            IconButton(
                                                onClick = {
                                                    viewModel.compileCode(htmlCode, cssCode, jsCode)
                                                    Toast.makeText(context, "Page Refreshed", Toast.LENGTH_SHORT).show()
                                                },
                                                modifier = Modifier.size(24.dp)
                                            ) {
                                                Icon(
                                                    Icons.Filled.Refresh,
                                                    contentDescription = "Refresh Web Canvas",
                                                    tint = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }
                                    }
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxWidth()
                                            .background(Color.White)
                                    ) {
                                        SandboxWebPreview(htmlContent = compiledHtml)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // LIST SITES / PROJECTS DIALOG
    if (showProjectsDialog) {
        AlertDialog(
            onDismissRequest = { showProjectsDialog = false },
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Filled.FolderOpen,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        "Code Websites Repository",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            text = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "Switch, manage, and delete your website creations.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                    
                    Button(
                        onClick = {
                            showProjectsDialog = false
                            showCreateDialog = true
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp)
                            .testTag("create_new_proj_action"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary
                        )
                    ) {
                        Icon(Icons.Filled.CreateNewFolder, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Create New Website Project")
                    }

                    if (allProjects.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(100.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("No projects yet", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    } else {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.heightIn(max = 280.dp)
                        ) {
                            items(allProjects) { project ->
                                val isCurrent = project.id == currentProject?.id
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            viewModel.loadProject(project)
                                            showProjectsDialog = false
                                        },
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (isCurrent) {
                                            MaterialTheme.colorScheme.primaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.surfaceVariant
                                        }
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = project.name,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 14.sp,
                                                color = if (isCurrent) {
                                                    MaterialTheme.colorScheme.onPrimaryContainer
                                                } else {
                                                    MaterialTheme.colorScheme.onSurface
                                                }
                                            )
                                            Text(
                                                text = "HTML: ${project.htmlCode.length} chars | CSS: ${project.cssCode.length} chars",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                fontSize = 11.sp
                                            )
                                        }
                                        Icon(
                                            Icons.Filled.Delete,
                                            contentDescription = "Delete",
                                            tint = if (isCurrent) MaterialTheme.colorScheme.error else Color.Gray,
                                            modifier = Modifier
                                                .size(20.dp)
                                                .clickable {
                                                    viewModel.deleteProject(project)
                                                }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showProjectsDialog = false }) {
                    Text("Close")
                }
            }
        )
    }

    // CREATE NEW PROJECT DIALOG
    if (showCreateDialog) {
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("New Project Name", fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    OutlinedTextField(
                        value = createNameInput,
                        onValueChange = { createNameInput = it },
                        placeholder = { Text("E.g., CSS Art, Portfolio, Bio") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("new_project_name_field")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (createNameInput.isBlank()) {
                            Toast.makeText(context, "Please enter a valid name", Toast.LENGTH_SHORT).show()
                        } else {
                            viewModel.createNewProject(createNameInput)
                            createNameInput = ""
                            showCreateDialog = false
                        }
                    },
                    modifier = Modifier.testTag("confirm_create_project_btn")
                ) {
                    Text("Create")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    // QUICK WEB TEMPLATES DIALOG
    if (showTemplatesDialog) {
        AlertDialog(
            onDismissRequest = { showTemplatesDialog = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Instant Code Templates", fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Select a visual demo to overwrite your editors instantly and run it in the browser sandbox.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    
                    TemplateItem(
                        title = "Neon Click Counter",
                        description = "Shows live reactive JS event triggers, glowing gradients, and CSS grid alignments.",
                        icon = Icons.Filled.AddCircle,
                        indicatorColor = Color(0xFFF43F5E),
                        onClick = {
                            viewModel.loadTemplate("neon_counter")
                            viewModel.compileCode(viewModel.htmlCode.value, viewModel.cssCode.value, viewModel.jsCode.value)
                            showTemplatesDialog = false
                            selectedTopTab = 1 // Switch to Render
                            Toast.makeText(context, "Neon Clicker Loaded", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.testTag("template_neon_counter")
                    )

                    TemplateItem(
                        title = "Infinite Rainbow Background",
                        description = "Features interval loops in JS changing CSS background coordinates smoothly.",
                        icon = Icons.Filled.Landscape,
                        indicatorColor = Color(0xFF8B5CF6),
                        onClick = {
                            viewModel.loadTemplate("rainbow_bg")
                            viewModel.compileCode(viewModel.htmlCode.value, viewModel.cssCode.value, viewModel.jsCode.value)
                            showTemplatesDialog = false
                            selectedTopTab = 1 // Switch to Render
                            Toast.makeText(context, "Rainbow Disco Loaded", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.testTag("template_rainbow_bg")
                    )

                    TemplateItem(
                        title = "Dynamic Todo List",
                        description = "Fully working local client-side Todo item compiler using dynamic list appending.",
                        icon = Icons.Filled.FeaturedPlayList,
                        indicatorColor = Color(0xFF4F46E5),
                        onClick = {
                            viewModel.loadTemplate("simple_list")
                            viewModel.compileCode(viewModel.htmlCode.value, viewModel.cssCode.value, viewModel.jsCode.value)
                            showTemplatesDialog = false
                            selectedTopTab = 1 // Switch to Render
                            Toast.makeText(context, "Todo compiler loaded", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.testTag("template_simple_list")
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showTemplatesDialog = false }) {
                    Text("Close")
                }
            }
        )
    }
}

@Composable
fun EditorSubTabBar(
    selectedTab: Int,
    onTabSelected: (Int) -> Unit
) {
    TabRow(
        selectedTabIndex = selectedTab,
        containerColor = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.primary,
        modifier = Modifier.fillMaxWidth()
    ) {
        Tab(
            selected = selectedTab == 0,
            onClick = { onTabSelected(0) },
            text = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Color(0xFFE34F26)) // HTML Orange
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("HTML", fontWeight = FontWeight.Bold)
                }
            },
            modifier = Modifier.testTag("editor_sub_tab_html")
        )
        Tab(
            selected = selectedTab == 1,
            onClick = { onTabSelected(1) },
            text = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Color(0xFF1572B6)) // CSS Blue
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("CSS", fontWeight = FontWeight.Bold)
                }
            },
            modifier = Modifier.testTag("editor_sub_tab_css")
        )
        Tab(
            selected = selectedTab == 2,
            onClick = { onTabSelected(2) },
            text = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Color(0xFFF7DF1E)) // JS Yellow/Orange
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("JS", fontWeight = FontWeight.Bold)
                }
            },
            modifier = Modifier.testTag("editor_sub_tab_js")
        )
    }
}

@Composable
fun CodeInputArea(
    tabIndex: Int,
    html: String,
    css: String,
    js: String,
    onHtmlChange: (String) -> Unit,
    onCssChange: (String) -> Unit,
    onJsChange: (String) -> Unit
) {
    val currentCode = when (tabIndex) {
        0 -> html
        1 -> css
        else -> js
    }

    val onCodeChange: (String) -> Unit = when (tabIndex) {
        0 -> onHtmlChange
        1 -> onCssChange
        else -> onJsChange
    }

    val guideHint = when (tabIndex) {
        0 -> "<!-- Enter HTML structure here -->"
        1 -> "/* Enter CSS classes and responsive rules here */"
        else -> "// Enter JavaScript, clicks, loops and functions here"
    }

    val lineNumbers = remember(currentCode) {
        val count = currentCode.count { it == '\n' } + 1
        (1..max(1, count)).toList()
    }

    val sideBarColor = MaterialTheme.colorScheme.surfaceVariant

    Row(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surfaceVariant)
    ) {
        // Line number system sidebar to reinforce high fidelity styling
        Column(
            modifier = Modifier
                .width(42.dp)
                .fillMaxHeight()
                .background(sideBarColor)
                .padding(top = 12.dp, bottom = 12.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.End
        ) {
            lineNumbers.forEach { num ->
                Text(
                    text = num.toString(),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    textAlign = TextAlign.End,
                    modifier = Modifier
                        .padding(end = 8.dp)
                        .height(20.dp)
                )
            }
        }

        // Horizontal divider line
        Box(
            modifier = Modifier
                .width(1.dp)
                .fillMaxHeight()
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f))
        )

        // Typing sandbox console
        var textFieldValueState by remember(tabIndex) {
            mutableStateOf(
                TextFieldValue(
                    text = currentCode,
                    selection = androidx.compose.ui.text.TextRange(currentCode.length)
                )
            )
        }

        BasicTextField(
            value = textFieldValueState,
            onValueChange = { newValue ->
                textFieldValueState = newValue
                onCodeChange(newValue.text)
            },
            textStyle = TextStyle(
                fontFamily = FontFamily.Monospace,
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onBackground,
                lineHeight = 20.sp
            ),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .padding(12.dp)
                .verticalScroll(rememberScrollState())
                .horizontalScroll(rememberScrollState())
                .testTag("code_text_field"),
            decorationBox = { innerTextField ->
                if (textFieldValueState.text.isEmpty()) {
                    Text(
                        text = guideHint,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                    )
                }
                innerTextField()
            }
        )
    }
}

@Composable
fun SandboxWebPreview(
    htmlContent: String,
    modifier: Modifier = Modifier
) {
    AndroidView(
        factory = { ctx ->
            WebView(ctx).apply {
                webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(view: WebView?, url: String?): Boolean {
                        return false // keep execution local
                    }
                }
                webChromeClient = WebChromeClient()
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.useWideViewPort = true
                settings.loadWithOverviewMode = true
                settings.allowFileAccess = true
                
                // Keep performance stable
                setInitialScale(1)
            }
        },
        update = { webView ->
            webView.loadDataWithBaseURL("https://sandboxedapp.local", htmlContent, "text/html", "UTF-8", null)
        },
        modifier = modifier.fillMaxSize()
    )
}

@Composable
fun TemplateItem(
    title: String,
    description: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    indicatorColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onClick() },
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(indicatorColor.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = indicatorColor,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 11.sp,
                    maxLines = 2
                )
            }
        }
    }
}
